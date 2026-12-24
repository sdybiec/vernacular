/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.edit.file.ModelFileResource;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.FeatureIcons;
import com.humanfactor.emf.vernacular.model.FigureDesign;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.Palette;
import com.humanfactor.emf.vernacular.model.ShapeDesign;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * The icons of an application: the designs in its Vernacular model files, and
 * the SVG files made from them, in the {@code icons} folder beside each model
 * file.
 *
 * <pre>
 * IconSet icons = IconSet.load(List.of(LibraryPackage.eINSTANCE), URI.createFileURI("model/library.vernacular"));
 * icons.addDesigns();
 * icons.save();
 * </pre>
 *
 * A test of the application keeps its icons current:
 *
 * <pre>
 * assertEquals(List.of(), IconSet.load(packages, files).check());
 * </pre>
 *
 * Run with {@code -Dcom.humanfactor.emf.vernacular.icons.update=true}, the same
 * test writes what is missing or out of date instead.
 */
public final class IconSet {

	/** The system property that makes {@link #check} write the icons, when {@code true}. */
	public static final String UPDATE_PROPERTY = "com.humanfactor.emf.vernacular.icons.update";

	/** The most that two colors' lightness, from 0 to 100, can differ for them to look the same in grays. */
	private static final double AS_LIGHT = 10;

	/** The folder of the icons, beside the model file. */
	public static final String FOLDER = "icons";

	private static final String EXTENSION = ".svg";

	private static final String DISABLED = "-disabled";

	private final List<EPackage> packages;

	private final List<VernacularModel> files;

	private final URIConverter converter;

	/** The model files to write. */
	private final Set<VernacularModel> changed = new LinkedHashSet<>();

	/**
	 * The icons of models that are loaded, each in a resource.
	 *
	 * @param packages the application's packages, whose classes get icons
	 * @param files    their Vernacular model files
	 */
	public IconSet(List<EPackage> packages, List<VernacularModel> files) {
		this.packages = List.copyOf(packages);
		this.files = List.copyOf(files);
		ResourceSet resourceSet = files.isEmpty() || files.getFirst().eResource() == null ? null
				: files.getFirst().eResource().getResourceSet();
		converter = resourceSet == null ? URIConverter.INSTANCE : resourceSet.getURIConverter();
	}

	/**
	 * Loads the icons of model files.
	 *
	 * @throws RuntimeException if a file cannot be read or isn't a Vernacular
	 *                          model file
	 */
	public static IconSet load(List<EPackage> packages, URI... files) {
		return load(packages, List.of(files), URIConverter.INSTANCE);
	}

	/** Loads the icons of model files, reading and writing through a URI converter. */
	public static IconSet load(List<EPackage> packages, List<URI> files, URIConverter converter) {
		ResourceSet resourceSet = new ResourceSetImpl();
		resourceSet.setURIConverter(converter);
		resourceSet.getPackageRegistry().put(VernacularPackage.eNS_URI, VernacularPackage.eINSTANCE);
		resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().put(VernacularFiles.FILE_EXTENSION,
				new ModelFileResource.Factory());
		List<VernacularModel> models = new ArrayList<>();
		for (URI file : files) {
			Resource resource = resourceSet.getResource(file, true);
			if (resource.getContents().isEmpty() || !(resource.getContents().getFirst() instanceof VernacularModel model)) {
				throw new IllegalArgumentException(file + " is not a Vernacular model file");
			}
			models.add(model);
		}
		return new IconSet(packages, models);
	}

	/**
	 * Gives every concrete class, and every group and partition node, that has
	 * neither an icon nor a design a generated design, and makes the generated designs again for the model and
	 * palette as they are now. Leaves alone every design that somebody changed
	 * and every image that isn't made from a design. Files without a palette
	 * between them get one.
	 *
	 * @return whether this changed a model
	 */
	public boolean addDesigns() {
		Map<EClass, VernacularModel> targets = targets();
		if (targets.isEmpty()) {
			return false;
		}
		Set<VernacularModel> before = new HashSet<>(changed);
		changed.clear();
		if (palettes().isEmpty()) {
			VernacularModel first = targets.values().iterator().next();
			first.setPalette(IconDefaults.palette());
			changed.add(first);
		}
		List<String> colors = new IconColors(palettes()).names();
		if (!colors.isEmpty()) {
			Map<EClass, IconDefaults.Shade> shades = IconDefaults.shades(List.copyOf(targets.keySet()), colors);
			addDesigns(targets, shades);
			addGroupDesigns(shades, colors.getFirst());
		}
		addImages();
		boolean any = !changed.isEmpty();
		changed.addAll(before);
		return any;
	}

	private void addDesigns(Map<EClass, VernacularModel> targets, Map<EClass, IconDefaults.Shade> shades) {
		List<EClass> generated = new ArrayList<>();
		Set<String> taken = new HashSet<>();
		targets.forEach((eClass, file) -> {
			ClassIcons entry = entry(file, eClass);
			if (entry == null || entry.getIcon() == null && blank(entry.getImage())
					|| entry.getIcon() != null && entry.getIcon().isGenerated()) {
				generated.add(eClass);
			} else if (entry.getIcon() != null && entry.getIcon().getFigure() != null) {
				taken.add(entry.getIcon().getFigure().getText());
			}
		});
		// A class keeps its letters when others come: people know their icons.
		Map<EClass, String> letters = new LinkedHashMap<>();
		for (EClass each : generated) {
			ClassIcons entry = entry(targets.get(each), each);
			String had = entry == null || entry.getIcon() == null || entry.getIcon().getFigure() == null ? null
					: entry.getIcon().getFigure().getText();
			if (had != null && IconDefaults.fits(had, each.getName()) && taken.add(had)) {
				letters.put(each, had);
			}
		}
		for (EClass each : generated) {
			String own = letters.computeIfAbsent(each, key -> IconDefaults.letters(each.getName(), taken));
			taken.add(own);
			VernacularModel file = targets.get(each);
			IconDesign design = IconDefaults.design(own, shades.get(each));
			ClassIcons entry = entry(file, each);
			if (entry == null) {
				entry = VernacularFactory.eINSTANCE.createClassIcons();
				entry.setName(each.getName());
				file.getIcons().add(entry);
			}
			if (!EcoreUtil.equals(entry.getIcon(), design)) {
				entry.setIcon(design);
				changed.add(file);
			}
		}
	}

	/**
	 * Gives the group and partition nodes that the navigator shows designs that
	 * go with what they hold: the figure and color of its class on a square,
	 * lighter for partitions.
	 */
	private void addGroupDesigns(Map<EClass, IconDefaults.Shade> shades, String color) {
		GroupNodes nodes = new GroupNodes(packages, files, this::packageOf);
		Map<EReference, VernacularModel> references = new LinkedHashMap<>();
		for (EPackage ePackage : packages) {
			VernacularModel first = files.stream().filter(each -> packageOf(each) == ePackage).findFirst().orElse(null);
			for (var classifier : first == null ? List.<EClassifier>of() : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass) {
					for (EReference each : eClass.getEReferences()) {
						if (nodes.isGrouped(each) || nodes.isPartitioned(each)) {
							references.put(each, fileOf(each, ePackage, first));
						}
					}
				}
			}
		}
		Map<EReference, FigureDesign> figures = figures(references, shades.keySet());
		references.forEach((reference, file) -> {
			FeatureIcons entry = entry(file, reference);
			IconDesign group = IconDefaults.group(figures.get(reference), designOf(reference.getEReferenceType(),
					shades.keySet()), shadeOf(reference, shades, color));
			if (nodes.isGrouped(reference)) {
				replace(file, reference, entry, FeatureIcons::getImage, FeatureIcons::getIcon, FeatureIcons::setIcon, group);
			}
			if (nodes.isPartitioned(reference)) {
				IconDesign designed = entry == null ? null : entry.getIcon();
				boolean usable = designed != null && !designed.isGenerated() && designed.getShape() != null
						&& designed.getFigure() != null;
				replace(file, reference, entry(file, reference), FeatureIcons::getPartitionImage,
						FeatureIcons::getPartitionIcon, FeatureIcons::setPartitionIcon,
						IconDefaults.partition(usable ? designed : group));
			}
		});
	}

	/**
	 * A figure for each group: its class's, or letters of its own when another
	 * group shows that. A group keeps the figure it has when others come.
	 */
	private Map<EReference, FigureDesign> figures(Map<EReference, VernacularModel> references, Set<EClass> classes) {
		Map<EReference, FigureDesign> figures = new LinkedHashMap<>();
		Set<String> taken = new HashSet<>();
		Map<EReference, FigureDesign> had = new LinkedHashMap<>();
		Map<EReference, FigureDesign> ofClass = new HashMap<>();
		references.forEach((reference, file) -> {
			IconDesign design = designOf(reference.getEReferenceType(), classes);
			ofClass.put(reference, design == null ? null : design.getFigure());
			FeatureIcons entry = entry(file, reference);
			IconDesign now = entry == null ? null : entry.getIcon() != null ? entry.getIcon() : entry.getPartitionIcon();
			if (now != null && now.getFigure() != null) {
				if (now.isGenerated()) {
					had.put(reference, now.getFigure());
				} else {
					taken.add(IconDefaults.key(now.getFigure()));
				}
			}
		});
		had.forEach((reference, figure) -> {
			FigureDesign shared = ofClass.get(reference);
			if (shared != null && IconDefaults.key(shared).equals(IconDefaults.key(figure))
					&& taken.add(IconDefaults.key(shared))) {
				figures.put(reference, shared);
			}
		});
		had.forEach((reference, figure) -> {
			FigureDesign shared = ofClass.get(reference);
			if (!figures.containsKey(reference)) {
				if (shared != null && taken.add(IconDefaults.key(shared))) {
					figures.put(reference, shared);
				} else if (figure.getFigure() == null && IconDefaults.fits(figure.getText(), reference.getName())
						&& taken.add(figure.getText())) {
					figures.put(reference, IconDefaults.letters(figure.getText()));
				}
			}
		});
		for (EReference reference : references.keySet()) {
			FigureDesign shared = ofClass.get(reference);
			if (!figures.containsKey(reference)) {
				if (shared == null || !taken.add(IconDefaults.key(shared))) {
					String own = IconDefaults.letters(reference.getName(), taken);
					taken.add(own);
					shared = IconDefaults.letters(own);
				}
				figures.put(reference, shared);
			}
		}
		return figures;
	}

	/** Puts a generated design where there is neither an image nor a design, or an older generated one. */
	private void replace(VernacularModel file, EReference reference, FeatureIcons entry,
			Function<FeatureIcons, String> image, Function<FeatureIcons, IconDesign> now,
			BiConsumer<FeatureIcons, IconDesign> set, IconDesign design) {
		IconDesign had = entry == null ? null : now.apply(entry);
		if (had == null ? entry != null && !blank(image.apply(entry))
				: !had.isGenerated() || EcoreUtil.equals(had, design)) {
			return;
		}
		FeatureIcons changing = entry;
		if (changing == null) {
			EClass owner = reference.getEContainingClass();
			ClassIcons ofClass = entry(file, owner);
			if (ofClass == null) {
				ofClass = VernacularFactory.eINSTANCE.createClassIcons();
				ofClass.setName(owner.getName());
				file.getIcons().add(ofClass);
			}
			changing = VernacularFactory.eINSTANCE.createFeatureIcons();
			changing.setName(reference.getName());
			ofClass.getFeatures().add(changing);
		}
		set.accept(changing, design);
		changed.add(file);
	}

	/** The design of a class's icon, if it is one of these and has a figure. */
	private IconDesign designOf(EClass eClass, Set<EClass> classes) {
		if (!classes.contains(eClass)) {
			return null;
		}
		IconDesign design = null;
		for (VernacularModel file : files) {
			ClassIcons entry = packageOf(file) == eClass.getEPackage() ? entry(file, eClass) : null;
			if (entry != null && (entry.getIcon() != null || !blank(entry.getImage()))) {
				design = entry.getIcon();
			}
		}
		return design == null || design.getFigure() == null || IconDefaults.key(design.getFigure()) == null ? null : design;
	}

	/** The color of what a reference holds: its class's, or of the first of its class's subclasses. */
	private static IconDefaults.Shade shadeOf(EReference reference, Map<EClass, IconDefaults.Shade> shades,
			String color) {
		EClass type = reference.getEReferenceType();
		if (shades.containsKey(type)) {
			return shades.get(type);
		}
		for (EPackage ePackage : packagesOf(shades.keySet())) {
			for (var classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass && shades.containsKey(eClass) && type.isSuperTypeOf(eClass)) {
					return shades.get(eClass);
				}
			}
		}
		return new IconDefaults.Shade(color, 0);
	}

	private static Set<EPackage> packagesOf(Set<EClass> classes) {
		Set<EPackage> packages = new LinkedHashSet<>();
		classes.forEach(each -> packages.add(each.getEPackage()));
		return packages;
	}

	/** Gives each design without an image the image that is made from it. */
	private void addImages() {
		for (VernacularModel file : files) {
			List<IconHolder> holders = IconHolder.of(file);
			Set<String> used = new HashSet<>();
			holders.forEach(holder -> used.add(holder.getImage()));
			for (IconHolder holder : holders) {
				if (holder.getDesign() != null && blank(holder.getImage())) {
					holder.setImage(unused(file, holder.name(), used));
					changed.add(file);
				}
			}
		}
	}

	private String unused(VernacularModel file, String name, Set<String> used) {
		for (int i = 1;; i++) {
			String image = FOLDER + "/" + name + (i == 1 ? "" : "-" + i) + EXTENSION;
			URI uri = resolve(file, image);
			// Files in one folder share its icons folder, and a drawing somebody made may have the name.
			boolean elsewhere = files.stream().filter(each -> each != file).anyMatch(each -> IconHolder.of(each).stream()
					.anyMatch(holder -> uri.equals(resolve(each, holder.getImage()))));
			if (!elsewhere && !made(uri) && used.add(image)) {
				return image;
			}
		}
	}

	/** Whether there is a file that wasn't made from a design. */
	private boolean made(URI uri) {
		String text = read(uri);
		return text != null && !text.contains(IconRenderer.MARK);
	}

	/**
	 * What is wrong with the designs: ones that can't be drawn, that nothing
	 * shows, or whose class is gone.
	 */
	public List<String> problems() {
		return findProblems().stream().map(IconProblem::message).toList();
	}

	/** The {@linkplain #problems problems}, each with what it is about. */
	public List<IconProblem> findProblems() {
		List<IconProblem> problems = new ArrayList<>();
		render(problems);
		return problems;
	}

	/**
	 * Classes, groups or partitions whose icons are easily mistaken for each other's: they are the
	 * same, or differ only in a color that is as light, which doesn't show in grays. It is about the later of the two.
	 */
	public List<IconProblem> findLookalikes() {
		IconColors colors = new IconColors(palettes());
		Map<List<Object>, List<IconHolder>> alike = new LinkedHashMap<>();
		for (IconHolder holder : designed()) {
			if ((holder.settings() instanceof ClassIcons || holder.settings() instanceof FeatureIcons)
					&& colors.problems(holder.getDesign()).isEmpty()) {
				alike.computeIfAbsent(List.of(holder.design(), IconRenderer.render(uncolored(holder.getDesign()), colors, false)),
						key -> new ArrayList<>()).add(holder);
			}
		}
		List<IconProblem> found = new ArrayList<>();
		for (List<IconHolder> holders : alike.values()) {
			for (int i = 1; i < holders.size(); i++) {
				IconHolder holder = holders.get(i);
				for (IconHolder other : holders.subList(0, i)) {
					// A later file can give a class another icon in place of an earlier one's.
					String how = other.what().equals(holder.what()) ? null
							: alike(holder.getDesign(), other.getDesign(), colors);
					if (how != null) {
						found.add(new IconProblem(holder.getDesign(), holder.what() + how + other.what()));
						break;
					}
				}
			}
		}
		return found;
	}

	private static String alike(IconDesign design, IconDesign other, IconColors colors) {
		if (IconRenderer.render(design, colors, false).equals(IconRenderer.render(other, colors, false))) {
			return " looks the same as ";
		}
		double difference = Math.abs(lightness(design, colors) - lightness(other, colors));
		return difference < AS_LIGHT ? " differs only in color, not in grays, from " : null;
	}

	/** How light an icon's largest part is, from 0 to 100. */
	private static double lightness(IconDesign design, IconColors colors) {
		ShapeDesign shape = design.getShape();
		int color = shape != null ? Colors.shade(colors.get(shape.getFill()), shape.getTint())
				: design.getFigure().getColor() != null ? colors.get(design.getFigure().getColor()) : Colors.BLACK;
		return Colors.lab(color)[0];
	}

	/** A copy of a design with all in the same color, for comparing the rest. */
	private static IconDesign uncolored(IconDesign design) {
		IconDesign copy = EcoreUtil.copy(design);
		String gray = "#808080";
		if (copy.getShape() != null) {
			copy.getShape().setFill(gray);
			copy.getShape().setTint(0);
			copy.getShape().setStroke(null);
		}
		if (copy.getFigure() != null) {
			copy.getFigure().setColor(null);
		}
		copy.getBadges().forEach(badge -> badge.setColor(gray));
		return copy;
	}

	/** Everything in the files that has a design, in their order. */
	public List<IconHolder> designed() {
		return files.stream().flatMap(file -> IconHolder.of(file).stream()).filter(each -> each.getDesign() != null)
				.toList();
	}

	/** The names of the palette's colors, with their values as {@code #rrggbb}. */
	public Map<String, String> colors() {
		IconColors colors = new IconColors(palettes());
		Map<String, String> found = new LinkedHashMap<>();
		colors.names().forEach(name -> found.put(name, Colors.format(colors.get(name))));
		return found;
	}

	/** What keeps a design from being drawn, such as {@code has a shape with no color}. */
	public List<String> problems(IconDesign design) {
		return new IconColors(palettes()).problems(design);
	}

	/**
	 * Draws a design, which needn't be in a file, with the palette's colors.
	 *
	 * @param disabled whether to draw it for something disabled, in light grays
	 * @return the SVG, or {@code null} if the design has {@linkplain #problems(IconDesign) problems}
	 */
	public String draw(IconDesign design, boolean disabled) {
		IconColors colors = new IconColors(palettes());
		return colors.problems(design).isEmpty() ? IconRenderer.render(design, colors, disabled) : null;
	}

	/** Where the image of something with an icon is, or {@code null} if it has none. */
	public URI imageOf(IconHolder holder) {
		return resolve((VernacularModel) EcoreUtil.getRootContainer(holder.settings()), holder.getImage());
	}

	/** Where the image is that shows the same as another, disabled. */
	public static URI disabledOf(URI image) {
		return disabled(image);
	}

	/** A path for the image of a design that has none yet, which no other image has. */
	public String newImage(IconHolder holder) {
		VernacularModel file = (VernacularModel) EcoreUtil.getRootContainer(holder.settings());
		Set<String> used = new HashSet<>();
		IconHolder.of(file).forEach(each -> used.add(each.getImage()));
		return unused(file, holder.name(), used);
	}

	/**
	 * The files made from the designs, and what each is to hold: one for each
	 * image, and one in grays for showing it disabled. Leaves out designs with
	 * {@linkplain #problems problems}.
	 */
	public Map<URI, String> images() {
		return render(new ArrayList<>());
	}

	private Map<URI, String> render(List<IconProblem> problems) {
		IconColors colors = new IconColors(palettes());
		problems.addAll(colors.paletteProblems());
		Map<URI, String> images = new LinkedHashMap<>();
		for (VernacularModel file : files) {
			EPackage ePackage = packageOf(file);
			Set<String> gone = new HashSet<>();
			for (IconHolder holder : IconHolder.of(file)) {
				String target = holder.getDesign() == null || ePackage == null ? null : gone(holder.settings(), ePackage);
				if (target != null && gone.add(target)) {
					problems.add(new IconProblem(holder.settings(), target));
				}
				render(file, holder, colors, images, problems);
			}
		}
		return images;
	}

	/** What is missing from the model that a setting with a design is about, or {@code null} if it is there. */
	private static String gone(EObject settings, EPackage ePackage) {
		EObject entry = settings;
		while (!(entry instanceof ClassEntry)) {
			entry = entry.eContainer();
		}
		String name = ((ClassEntry) entry).getName();
		if (!(ePackage.getEClassifier(name) instanceof EClass eClass)) {
			return name + " has an icon design, but there is no such class";
		}
		return settings instanceof FeatureIcons feature && eClass.getEStructuralFeature(feature.getName()) == null
				? name + "." + feature.getName() + " has an icon design, but there is no such feature"
				: null;
	}

	private void render(VernacularModel file, IconHolder holder, IconColors colors, Map<URI, String> images,
			List<IconProblem> found) {
		IconDesign design = holder.getDesign();
		String image = holder.getImage();
		Consumer<String> problems = message -> found.add(new IconProblem(design, holder.what() + " " + message));
		if (design == null) {
			return;
		}
		List<String> mistakes = colors.problems(design);
		mistakes.forEach(problems);
		if (blank(image)) {
			problems.accept("has a design but no image; generate the icons to give it one");
			return;
		}
		if (!image.endsWith(EXTENSION) || image.endsWith(DISABLED + EXTENSION) || !URI.createURI(image).isRelative()) {
			problems.accept("has a design, but its image, " + image + ", isn't an SVG file made from it");
			return;
		}
		if (!mistakes.isEmpty()) {
			return;
		}
		URI uri = resolve(file, image);
		if (made(uri)) {
			problems.accept("has a design, but " + image + " wasn't made from it; remove the file or the design");
			return;
		}
		String text = IconRenderer.render(design, colors, false);
		String before = images.putIfAbsent(uri, text);
		if (before != null && !before.equals(text)) {
			problems.accept("has the same image as another design, " + image);
		} else {
			images.put(disabled(uri), IconRenderer.render(design, colors, true));
		}
	}

	private static URI disabled(URI image) {
		return image.trimFileExtension().trimSegments(1)
				.appendSegment(image.trimFileExtension().lastSegment() + DISABLED + EXTENSION);
	}

	/**
	 * Writes the model files that {@link #addDesigns} changed, and the images
	 * that are missing or out of date.
	 *
	 * @return the files written
	 */
	public List<URI> save() throws IOException {
		List<URI> written = new ArrayList<>();
		for (VernacularModel file : changed) {
			file.eResource().save(null);
			written.add(file.eResource().getURI());
		}
		changed.clear();
		written.addAll(saveImages());
		return written;
	}

	/**
	 * Writes only the images that are missing or out of date, for a tool that
	 * saves the model files itself.
	 *
	 * @return the files written
	 */
	public List<URI> saveImages() throws IOException {
		List<URI> written = new ArrayList<>();
		for (Map.Entry<URI, String> image : images().entrySet()) {
			if (!image.getValue().equals(read(image.getKey()))) {
				try (OutputStream out = converter.createOutputStream(image.getKey())) {
					out.write(image.getValue().getBytes(StandardCharsets.UTF_8));
				}
				written.add(image.getKey());
			}
		}
		return written;
	}

	/**
	 * What isn't as generating the icons would leave it: classes without an icon,
	 * designs with {@linkplain #problems problems}, and images that are missing
	 * or out of date. When the system property {@link #UPDATE_PROPERTY} is
	 * {@code true}, writes them first, and says only what is wrong then.
	 */
	public List<String> check() throws IOException {
		boolean update = Boolean.getBoolean(UPDATE_PROPERTY);
		if (update) {
			addDesigns();
			save();
		}
		List<String> found = new ArrayList<>(problems());
		String how = "; run with -D" + UPDATE_PROPERTY + "=true";
		IconSet generated = copy();
		if (generated.addDesigns()) {
			for (VernacularModel file : generated.changed) {
				found.add("The icon designs in " + file.eResource().getURI().lastSegment() + " are out of date" + how);
			}
		}
		images().forEach((uri, text) -> {
			String now = read(uri);
			if (!text.equals(now)) {
				found.add(uri.lastSegment() + (now == null ? " is missing" : " is out of date") + how);
			}
		});
		return found;
	}

	/** Whether {@link #addDesigns} would change a model. */
	public boolean needsDesigns() {
		return copy().addDesigns();
	}

	/** The same set in models of its own, to see what would change. */
	private IconSet copy() {
		ResourceSet resourceSet = new ResourceSetImpl();
		resourceSet.setURIConverter(converter);
		List<VernacularModel> copies = new ArrayList<>();
		for (VernacularModel file : files) {
			VernacularModel copy = EcoreUtil.copy(file);
			Resource resource = new ModelFileResource(file.eResource().getURI());
			resourceSet.getResources().add(resource);
			resource.getContents().add(copy);
			copies.add(copy);
		}
		return new IconSet(packages, copies);
	}

	/** The concrete classes, and the file that each has its icon in. */
	private Map<EClass, VernacularModel> targets() {
		Map<EClass, VernacularModel> targets = new LinkedHashMap<>();
		for (EPackage ePackage : packages) {
			VernacularModel file = files.stream().filter(each -> packageOf(each) == ePackage).findFirst().orElse(null);
			if (file != null) {
				for (var classifier : ePackage.getEClassifiers()) {
					if (classifier instanceof EClass eClass && !eClass.isAbstract() && !eClass.isInterface()
							&& !isMapEntry(eClass)) {
						targets.put(eClass, fileOf(eClass, ePackage, file));
					}
				}
			}
		}
		return targets;
	}

	/** The last file that has an entry for the class, as later files win, or else the package's first. */
	private VernacularModel fileOf(EClass eClass, EPackage ePackage, VernacularModel first) {
		VernacularModel found = first;
		for (VernacularModel each : files) {
			ClassIcons entry = packageOf(each) == ePackage ? entry(each, eClass) : null;
			if (entry != null && (entry.getIcon() != null || !blank(entry.getImage()))) {
				found = each;
			}
		}
		return found;
	}

	/** The last file that has an entry for the reference's icons, or else for its class's, or the package's first. */
	private VernacularModel fileOf(EReference reference, EPackage ePackage, VernacularModel first) {
		VernacularModel found = null;
		for (VernacularModel each : files) {
			if (packageOf(each) == ePackage && entry(each, reference) != null) {
				found = each;
			}
		}
		return found != null ? found : fileOf(reference.getEContainingClass(), ePackage, first);
	}

	private static FeatureIcons entry(VernacularModel file, EReference reference) {
		ClassIcons entry = entry(file, reference.getEContainingClass());
		return entry == null ? null : entry.getFeatures().stream()
				.filter(each -> reference.getName().equals(each.getName())).findFirst().orElse(null);
	}

	private static boolean isMapEntry(EClass eClass) {
		return "java.util.Map$Entry".equals(eClass.getInstanceClassName());
	}

	private EPackage packageOf(VernacularModel file) {
		return packages.stream().filter(each -> VernacularFiles.packageURI(each).equals(file.getPackageURI())).findFirst()
				.orElse(null);
	}

	private static ClassIcons entry(VernacularModel file, EClass eClass) {
		return file.getIcons().stream().filter(each -> eClass.getName().equals(each.getName())).findFirst().orElse(null);
	}

	private List<Palette> palettes() {
		return files.stream().map(VernacularModel::getPalette).filter(Objects::nonNull).toList();
	}

	private URI resolve(VernacularModel file, String image) {
		if (blank(image)) {
			return null;
		}
		URI uri = URI.createURI(image);
		URI base = file.eResource().getURI();
		return uri.isRelative() && !base.isRelative() ? uri.resolve(base) : uri;
	}

	private String read(URI uri) {
		if (!converter.exists(uri, null)) {
			return null;
		}
		try (InputStream in = converter.createInputStream(uri)) {
			// A checkout may have changed how lines end.
			return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
		} catch (IOException e) {
			return null;
		}
	}

	private static boolean blank(String text) {
		return text == null || text.isBlank();
	}
}
