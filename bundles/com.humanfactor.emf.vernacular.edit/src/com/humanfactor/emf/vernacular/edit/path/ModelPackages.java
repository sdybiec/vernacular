/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.path;

import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

/**
 * The packages a model is made of. A model's classes can be in one package, in
 * packages nested in it, and in packages of other {@code .ecore} files that
 * its classes refer to or extend.
 * <p>
 * A package knows the packages it uses, but not those that use it: a library
 * that contains people knows the package of {@code Person}, while
 * {@code Person} can't tell that a library contains it. {@link #connect}
 * records that, so a path such as {@code ^(Library).name} can be read from a
 * person. Documents and behaviors connect the packages they are given. Packages
 * loaded in one resource set, or registered in
 * {@link EPackage.Registry#INSTANCE} as generated ones are, need no connecting;
 * of several versions of one, the newest counts.
 */
public final class ModelPackages {

	private ModelPackages() {
	}

	/**
	 * Returns every package of a model, given any of its packages that uses the
	 * others: the package, those nested in the same outermost package, and,
	 * through the types and supertypes of their classes, every other package they
	 * use. Ecore itself is left out.
	 */
	public static List<EPackage> of(EPackage ePackage) {
		Scope scope = new Scope();
		scope.add(ePackage);
		scope.follow();
		return List.copyOf(scope.packages);
	}

	/** Whether two packages are the same or one is of the other's {@linkplain #of model}. */
	public static boolean areRelated(EPackage one, EPackage other) {
		return one == other || of(one).contains(other) || of(other).contains(one);
	}

	/**
	 * Records that a package uses the others of its {@linkplain #of model}, so
	 * that they find it. It can be called again, such as when more of a model has
	 * been loaded.
	 */
	public static void connect(EPackage ePackage) {
		for (EPackage used : of(ePackage)) {
			if (used != ePackage) {
				Users.of(used, true).add(ePackage);
			}
		}
	}

	/** The packages of a class's model, including those that use the class's package. */
	static Set<EPackage> around(Collection<EClass> classes) {
		Scope scope = new Scope();
		classes.forEach(eClass -> scope.add(eClass.getEPackage()));
		scope.follow();
		scope.addUsers();
		return scope.packages;
	}

	/**
	 * Returns the classes whose objects can be below an object of a class: the
	 * types of its containment references, their subclasses in any package of the
	 * model, and so on down, nearest first.
	 */
	public static List<EClass> descendants(EClass rootType) {
		Set<EPackage> scope = around(List.of(rootType));
		Set<EClass> found = new LinkedHashSet<>();
		Deque<EClass> queue = new ArrayDeque<>(List.of(rootType));
		while (!queue.isEmpty()) {
			for (EReference containment : queue.removeFirst().getEAllContainments()) {
				EClass type = containment.getEReferenceType();
				List<EClass> types = new ArrayList<>(List.of(type));
				// Any class is an EObject, so its subclasses would say nothing.
				if (type.getEPackage() != null && type.getEPackage() != EcorePackage.eINSTANCE) {
					types.addAll(subclasses(type, scope));
				}
				for (EClass candidate : types) {
					if (found.add(candidate)) {
						queue.addLast(candidate);
					}
				}
			}
		}
		return List.copyOf(found);
	}

	/** The subclasses of a class, those of its own package first. */
	private static List<EClass> subclasses(EClass type, Collection<EPackage> scope) {
		Set<EPackage> packages = new LinkedHashSet<>(List.of(type.getEPackage()));
		packages.addAll(scope);
		List<EClass> subclasses = new ArrayList<>();
		for (EPackage ePackage : packages) {
			for (EClassifier classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass && eClass != type && type.isSuperTypeOf(eClass)) {
					subclasses.add(eClass);
				}
			}
		}
		return subclasses;
	}

	/** The classes of a package's {@linkplain #of model}, its own first. */
	public static List<EClass> classes(EPackage ePackage) {
		Set<EPackage> packages = new LinkedHashSet<>(List.of(ePackage));
		packages.addAll(of(ePackage));
		List<EClass> classes = new ArrayList<>();
		for (EPackage each : packages) {
			for (EClassifier classifier : each.getEClassifiers()) {
				if (classifier instanceof EClass eClass) {
					classes.add(eClass);
				}
			}
		}
		return classes;
	}

	/**
	 * Finds a class by name from a package: the package's own, or else the only
	 * one of that name in the rest of its {@linkplain #of model}. A name that
	 * several other packages have is written with its package's name, as
	 * {@code person.Person}; any class can be.
	 *
	 * @return the class, or {@code null} if there is none
	 * @throws IllegalArgumentException if several packages have a class of the name
	 */
	public static EClass find(EPackage from, String name) {
		if (from.getEClassifier(name) instanceof EClass own) {
			return own;
		}
		int dot = name.lastIndexOf('.');
		String qualifier = dot < 0 ? null : name.substring(0, dot);
		List<EClass> found = classes(from).stream()
				.filter(each -> name.substring(dot + 1).equals(each.getName())
						&& (qualifier == null || qualifier.equals(each.getEPackage().getName())))
				.toList();
		if (found.size() > 1) {
			throw new IllegalArgumentException("several packages have a class '" + name + "': write "
					+ String.join(" or ", found.stream().map(ModelPackages::qualifiedName).toList()));
		}
		return found.isEmpty() ? null : found.get(0);
	}

	/** The shortest name {@link #find} finds a class by from a package. */
	public static String nameOf(EPackage from, EClass eClass) {
		if (eClass.getName() == null || eClass.getEPackage() == null) {
			return eClass.getName();
		}
		try {
			return find(from, eClass.getName()) == eClass ? eClass.getName() : qualifiedName(eClass);
		} catch (IllegalArgumentException e) {
			return qualifiedName(eClass);
		}
	}

	private static String qualifiedName(EClass eClass) {
		return eClass.getEPackage().getName() + "." + eClass.getName();
	}

	/** A set of packages that grows by what its classes use, and by what uses them. */
	private static final class Scope {
		final Set<EPackage> packages = new LinkedHashSet<>();
		private final Deque<EPackage> pending = new ArrayDeque<>();

		/** Adds a package's whole tree, from its outermost package down. */
		void add(EPackage ePackage) {
			if (ePackage == null || ePackage == EcorePackage.eINSTANCE) {
				return;
			}
			EPackage root = ePackage;
			while (root.getESuperPackage() != null) {
				root = root.getESuperPackage();
			}
			Deque<EPackage> tree = new ArrayDeque<>(List.of(root));
			while (!tree.isEmpty()) {
				EPackage next = tree.removeFirst();
				if (packages.add(next)) {
					pending.add(next);
					tree.addAll(next.getESubpackages());
				}
			}
		}

		/** Adds the packages that the classes of those added since use. */
		void follow() {
			while (!pending.isEmpty()) {
				for (EClassifier classifier : pending.removeFirst().getEClassifiers()) {
					if (classifier instanceof EClass eClass) {
						for (EClass superType : eClass.getEAllSuperTypes()) {
							add(superType.getEPackage());
						}
						for (EReference reference : eClass.getEAllReferences()) {
							if (reference.getEReferenceType() != null) {
								add(reference.getEReferenceType().getEPackage());
							}
						}
					}
				}
			}
		}

		/** Adds the packages that use any of these: connected, or else known by being loaded or registered. */
		void addUsers() {
			Set<EPackage> used = Set.copyOf(packages);
			Set<String> connected = new HashSet<>();
			for (EPackage each : used) {
				Users users = Users.of(each, false);
				for (EPackage user : users == null ? List.<EPackage>of() : users.get()) {
					connected.add(VernacularFiles.packageURI(user));
					add(user);
				}
			}
			Map<String, EPackage> newest = new LinkedHashMap<>();
			for (EPackage each : known(used)) {
				if (!packages.contains(each) && !connected.contains(VernacularFiles.packageURI(each))
						&& of(each).stream().anyMatch(used::contains)) {
					newest.merge(VernacularFiles.packageURI(each), each,
							(one, other) -> version(one).compareTo(version(other)) >= 0 ? one : other);
				}
			}
			newest.values().forEach(this::add);
			follow();
		}

		private static Version version(EPackage ePackage) {
			String version = VernacularFiles.modelVersion(ePackage);
			return new Version(version == null ? "0" : version);
		}

		private static Set<EPackage> known(Set<EPackage> packages) {
			Set<ResourceSet> resourceSets = new LinkedHashSet<>();
			for (EPackage each : packages) {
				if (each.eResource() != null && each.eResource().getResourceSet() != null) {
					resourceSets.add(each.eResource().getResourceSet());
				}
			}
			Set<EPackage> known = new LinkedHashSet<>();
			for (ResourceSet resourceSet : resourceSets) {
				for (Resource resource : List.copyOf(resourceSet.getResources())) {
					for (EObject root : resource.getContents()) {
						if (root instanceof EPackage ePackage) {
							known.add(ePackage);
						}
					}
				}
			}
			// The registry's descriptors stay as they are: reading them would load every model there is.
			for (Object registered : List.copyOf(EPackage.Registry.INSTANCE.values())) {
				if (registered instanceof EPackage ePackage) {
					known.add(ePackage);
				}
			}
			return known;
		}
	}

	/** A model version, in order. */
	private record Version(String text) implements Comparable<Version> {
		@Override
		public int compareTo(Version other) {
			return VernacularFiles.compareVersions(text, other.text);
		}
	}

	/** The packages connected to one they use, kept on it. */
	private static final class Users extends AdapterImpl {
		private final List<WeakReference<EPackage>> users = new ArrayList<>();

		static Users of(EPackage used, boolean create) {
			synchronized (used) {
				for (Adapter adapter : used.eAdapters()) {
					if (adapter instanceof Users found) {
						return found;
					}
				}
				if (!create) {
					return null;
				}
				Users created = new Users();
				used.eAdapters().add(created);
				return created;
			}
		}

		synchronized void add(EPackage user) {
			users.removeIf(each -> each.get() == null || each.get() == user);
			users.add(0, new WeakReference<>(user)); // the latest first
		}

		synchronized List<EPackage> get() {
			return users.stream().map(WeakReference::get).filter(each -> each != null).toList();
		}
	}
}
