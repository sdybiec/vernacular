/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;

import com.humanfactor.bindery.engine.xmi.XmiUpgrading;
import com.humanfactor.emf.emodel.EModel;
import com.humanfactor.emf.emodel.EModelEvolution;
import com.humanfactor.emf.emodel.EPackageDescriptorType;
import com.humanfactor.emf.emodel.VersionedEPackageDescriptor;
import com.humanfactor.emf.emodel.epackage.util.VersionedEPackageException;
import com.humanfactor.emf.emodel.evolutionbuilder.BaseEvolutionBuilder;
import com.humanfactor.emf.emodel.evolutionbuilder.EModelEvolutionBuilderFactory;
import com.humanfactor.emf.emodel.packageevolution.factory.EPackageEvolutionFactoryException;
import com.humanfactor.emf.emodel.packageevolution.factory.directory.DynamicEPackageEvolutionBuilder;
import com.humanfactor.emf.emodel.packageevolution.factory.directory.EPackageEvolutionBuilderFactory;
import com.humanfactor.emf.emodel.packageevolution.factory.metadataextractor.BaseMetadataExtractor;
import com.humanfactor.emf.emodel.packageevolution.factory.metadataextractor.MetadataExtractor;
import com.humanfactor.emf.emodel.packageevolution.factory.metadataextractor.URISegmentMetadataExtractor;
import com.humanfactor.emf.emodel.registry.IMigrator;
import com.humanfactor.emf.emodel.upgrade.EModelEvolutionModelUpgrader;
import com.humanfactor.emf.emodel.upgrade.copier.CopierMigrator;
import com.humanfactor.emf.emodel.upgrade.copier.MigrationLocality;
import com.humanfactor.emf.emodel.upgrade.copier.MigrationLocality.Locality;
import com.humanfactor.emf.emodel.upgrade.copier.NameMatchingVersionCopier;
import com.humanfactor.emf.emodel.upgrade.copier.VersionCopier;
import com.humanfactor.emf.upgrade.ModelEvolutionException;
import com.humanfactor.emf.upgrade.VersionException;
import com.humanfactor.emf.upgrade.VersionIdentifier;

/**
 * The versions of a model defined in {@code .ecore} files, and the
 * <a href="https://github.com/sdybiec/EMF-Model-Evolution">Cambium</a>
 * migrators between them, so that a {@link ModelDocument} opens models saved
 * with an older version upgraded.
 * <p>
 * Each version is an {@code .ecore} file named after the package, such as
 * {@code library.ecore}, anywhere under one folder, whose nsURI ends with the
 * package and the version: {@code http://www.example.org/library/2.0.0}. The
 * newest version is the model the application uses: take its package from
 * {@link #getCurrentPackage()}, so that upgraded models are made of the same
 * classes as new ones.
 *
 * <pre>
 * ModelEvolution evolution = ModelEvolution.builder(URI.createURI("platform:/plugin/com.example/model/versions/"), "library")
 * 		.versions("1.0.0", "2.0.0")
 * 		.migrator(ModelEvolution.renaming("http://www.example.org/library/1.0.0",
 * 				"http://www.example.org/library/2.0.0", "Writer/fullName:name"))
 * 		.build();
 * evolution.register();
 * EPackage library = evolution.getCurrentPackage();
 * </pre>
 *
 * A generated model uses Cambium's own tooling instead: its versions and
 * migrators are declared in {@code plugin.xml}, where Bindery finds them.
 */
public final class ModelEvolution {

	private final EModelEvolution evolution;
	private final String currentNsURI;

	private ModelEvolution(EModelEvolution evolution, String currentNsURI) {
		this.evolution = evolution;
		this.currentNsURI = currentNsURI;
	}

	/**
	 * Starts describing a model's versions.
	 *
	 * @param folder    the folder the versions' {@code .ecore} files are under,
	 *                  such as a {@code platform:/plugin} folder of the
	 *                  application's bundle
	 * @param packageId the package's name, which names its {@code .ecore} files
	 *                  and is the nsURI's second-to-last segment
	 */
	public static Builder builder(URI folder, String packageId) {
		return new Builder(folder, packageId);
	}

	/**
	 * A migrator from one version to the next whose only changes are renames,
	 * each {@code Class/old:new} for a feature or {@code Old:New} for a class,
	 * named as in the older version. Everything else is copied by name.
	 */
	public static IMigrator renaming(String sourceNsURI, String targetNsURI, String... renames) {
		return new RenamingMigrator(sourceNsURI, targetNsURI, List.of(renames));
	}

	/** Cambium's evolution, for its own API. */
	public EModelEvolution getEModelEvolution() {
		return evolution;
	}

	/** The nsURI of the newest version, which is the content type of models the application saves. */
	public String getCurrentNsURI() {
		return currentNsURI;
	}

	/** The package of the newest version: the model the application uses. */
	public EPackage getCurrentPackage() {
		return getPackage(currentNsURI);
	}

	/**
	 * The package of a version.
	 *
	 * @throws IllegalArgumentException if no version has that nsURI
	 */
	public EPackage getPackage(String nsURI) {
		try {
			EModel model = evolution.findEModel(nsURI);
			if (model == null) {
				throw new IllegalArgumentException("No version has the nsURI " + nsURI);
			}
			return model.getRootEPackage().getEPackage();
		} catch (ModelEvolutionException e) {
			throw new IllegalArgumentException("No version has the nsURI " + nsURI, e);
		}
	}

	/**
	 * Makes every version known to EMF, each with an XMI resource factory for
	 * its content type, and has Bindery upgrade models of older versions as
	 * they open.
	 */
	public void register() {
		for (EModel model : evolution.getModels()) {
			for (VersionedEPackageDescriptor descriptor : model.getDependentEPackages()) {
				EPackage ePackage = descriptor.getEPackage();
				EPackage.Registry.INSTANCE.put(ePackage.getNsURI(), ePackage);
				// Cambium creates each version's resource by its content type, the nsURI.
				Resource.Factory.Registry.INSTANCE.getContentTypeToFactoryMap().putIfAbsent(ePackage.getNsURI(),
						new XMIResourceFactoryImpl());
			}
		}
		XmiUpgrading.getDefault().register(new EModelEvolutionModelUpgrader(evolution));
	}

	/** Describes a model's versions and the migrators between them. */
	public static final class Builder {

		private final URI folder;
		private final String packageId;
		private final List<String> versions = new ArrayList<>();
		private final List<IMigrator> migrators = new ArrayList<>();

		private Builder(URI folder, String packageId) {
			this.folder = folder;
			this.packageId = packageId;
		}

		/** The model's versions, such as {@code 1.0.0}, oldest first; the last is the current one. */
		public Builder versions(String... names) {
			versions.addAll(List.of(names));
			return this;
		}

		/** A migrator from one version to the next. */
		public Builder migrator(IMigrator migrator) {
			migrators.add(migrator);
			return this;
		}

		/**
		 * Reads the versions' {@code .ecore} files and links the migrators.
		 *
		 * @throws IllegalStateException if a version is missing or not a
		 *                               version number, or Cambium cannot
		 *                               read the files
		 */
		public ModelEvolution build() {
			if (versions.isEmpty()) {
				throw new IllegalStateException("A model evolution needs at least one version");
			}
			List<VersionIdentifier> ids = new ArrayList<>();
			for (String version : versions) {
				try {
					ids.add(new VersionIdentifier(version));
				} catch (VersionException e) {
					throw new IllegalStateException("Not a version number: " + version, e);
				}
			}
			EModelEvolution evolution;
			try {
				evolution = new EModelEvolutionBuilderFactory(new Scanner(folder, packageId, ids, migrators))
						.createEModelEvolution();
			} catch (Exception e) {
				throw new IllegalStateException("Cannot read the versions of " + packageId + " under " + folder, e);
			}
			String current = null;
			for (EModel model : evolution.getModels()) {
				if (ids.get(ids.size() - 1).equals(model.getVersionId())) {
					current = model.getRootEPackage().getNsURI();
				}
			}
			if (current == null) {
				throw new IllegalStateException(
						"No " + packageId + ".ecore of version " + versions.get(versions.size() - 1) + " under " + folder);
			}
			return new ModelEvolution(evolution, current);
		}
	}

	/** Builds the versions by scanning a folder for the package's {@code .ecore} files. */
	private static final class Scanner extends BaseEvolutionBuilder {

		private final URI folder;
		private final String packageId;
		private final List<VersionIdentifier> versions;
		private final List<IMigrator> migrators;

		Scanner(URI folder, String packageId, List<VersionIdentifier> versions, List<IMigrator> migrators) {
			this.folder = folder;
			this.packageId = packageId;
			this.versions = versions;
			this.migrators = migrators;
		}

		@Override
		public EPackageEvolutionBuilderFactory getPackageEvolutionBuilderFactory() {
			return id -> List.of(new DynamicEPackageEvolutionBuilder(folder, new String[] { packageId + ".ecore" },
					new NsUriMetadataExtractor()));
		}

		@Override
		protected String[] getPackageIds() {
			return new String[] { packageId };
		}

		@Override
		public String getNSURIRegExPattern() {
			return ".*/" + Pattern.quote(packageId) + "/\\d+\\.\\d+\\.\\d+$";
		}

		@Override
		protected String getFileExtension(VersionedEPackageDescriptor descriptor) {
			return "xmi";
		}

		@Override
		public void buildEModels() throws VersionedEPackageException {
			EModel next = null;
			for (int i = versions.size() - 1; i >= 0; i--) {
				EModel model = createEModel(packageId, versions.get(i), EPackageDescriptorType.DYNAMIC, next);
				eModelEvolution.getModels().add(model);
				next = model;
			}
			autoWireScannedMigrators(migrators);
		}
	}

	/** Version and package from an {@code .ecore} file's own nsURI, {@code http://<host>/.../<package>/<version>}. */
	private static final class NsUriMetadataExtractor extends BaseMetadataExtractor {

		@Override
		public VersionIdentifier extractVersion(URI ecoreFileURI) throws EPackageEvolutionFactoryException {
			URI ns = URI.createURI(getNsURI(ecoreFileURI));
			try {
				return new VersionIdentifier(ns.segment(ns.segmentCount() - 1));
			} catch (VersionException e) {
				throw new EPackageEvolutionFactoryException(e);
			}
		}

		@Override
		public String extractPackageId(URI ecoreFileURI) throws EPackageEvolutionFactoryException {
			URI ns = URI.createURI(getNsURI(ecoreFileURI));
			return ns.segment(ns.segmentCount() - 2);
		}

		@Override
		public String extractNsURISchemeAndHostName(URI ecoreFileURI) throws EPackageEvolutionFactoryException {
			URI ns = URI.createURI(getNsURI(ecoreFileURI));
			return ns.scheme() + "://" + ns.host();
		}
	}

	/** Copies by name, with renames; reads and writes only the objects it copies (L0). */
	@MigrationLocality(Locality.L0)
	private static final class RenamingMigrator extends CopierMigrator {

		private final List<String> renames;

		RenamingMigrator(String sourceNsURI, String targetNsURI, List<String> renames) {
			super(sourceNsURI, targetNsURI);
			for (String rename : renames) {
				if (!rename.matches("[^/:]+(/[^/:]+)?:[^/:]+")) {
					throw new IllegalArgumentException("A rename is Class/old:new or Old:New, not " + rename);
				}
			}
			this.renames = renames;
		}

		@Override
		public VersionCopier createCopier(EModel targetEModel) {
			return new RenamingCopier(targetEModel, renames);
		}
	}

	private static final class RenamingCopier extends NameMatchingVersionCopier {

		private static final long serialVersionUID = 1L;

		RenamingCopier(EModel targetEModel, List<String> renames) {
			super(targetEModel);
			for (String rename : renames) {
				String[] names = rename.split(":");
				int slash = names[0].indexOf('/');
				if (slash < 0) {
					declareClassRename(names[0], names[1]);
				} else {
					declareFeatureRename(names[0].substring(0, slash), names[0].substring(slash + 1), names[1]);
				}
			}
		}

		@Override
		protected MetadataExtractor getMetadataExtractor() {
			// nsURIs shaped http://<host>/<package>/<version>.
			return new URISegmentMetadataExtractor(0, 0, 1, "http");
		}

		@Override
		public void finalize(EObject sourceEObject, EObject copiedEObject) {
			// Renames need nothing once an object is copied.
		}
	}
}
