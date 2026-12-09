/**
 * Test model.
 */
package test.lib_run.library.app;

import org.eclipse.emf.common.notify.AdapterFactory;

import org.eclipse.emf.common.util.URI;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;

import org.eclipse.emf.ecore.resource.URIConverter;

import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;

import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;

import org.vernacular.app.ModelDocument;

import org.vernacular.edit.Presentation;
import org.vernacular.edit.PresentationAdapterFactory;

import org.vernacular.edit.delete.DeletionRules;

import org.vernacular.edit.file.VernacularFiles;

import org.vernacular.validation.ModelRules;
import org.vernacular.validation.ValidatorRegistry;
import org.vernacular.validation.VernacularValidator;

import test.lib_run.library.LibraryPackage;

import test.lib_run.library.provider.LibraryItemProviderAdapterFactory;

/**
 * <!-- begin-user-doc -->
 * The Library model and the application's one document, which the
 * navigator, editors and actions share.
 * <!-- end-user-doc -->
 * @generated
 */
public final class LibraryModel {
	/**
	 * The file extension of the application's models.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static final String EXTENSION = "library";

	/**
	 * The class each document holds one of.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static final EClass ROOT_CLASS = LibraryPackage.Literals.LIBRARY;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private static ModelDocument document;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private LibraryModel() {
	}

	/**
	 * The application's document, shared by the navigator, editors and actions.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static synchronized ModelDocument getDocument() {
		if (document == null) {
			loadPresentation();
			document = new ModelDocument(ROOT_CLASS, new PresentationAdapterFactory(createItemProviders(),
					Presentation.fromAnnotations()), DeletionRules.fromAnnotations());
			document.enableValidation(new VernacularValidator(createValidators()));
		}
		return document;
	}

	/**
	 * Loads the Vernacular model files in the application's {@code model/} folder onto the model's packages,
	 * so the presentation they hold is used. A file that isn't there is left out.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static void loadPresentation() {
		loadPresentation(LibraryPackage.eINSTANCE, "library.vernacular");
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private static void loadPresentation(EPackage ePackage, String file) {
		URI uri = URI.createPlatformPluginURI("/lib.run.app/model/" + file, true);
		if (URIConverter.INSTANCE.exists(uri, null)) {
			VernacularFiles.load(ePackage, uri);
		}
	}

	/**
	 * The item providers that give the model's labels, icons, children and properties.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static AdapterFactory createItemProviders() {
		ComposedAdapterFactory itemProviders = new ComposedAdapterFactory();
		itemProviders.addAdapterFactory(new ResourceItemProviderAdapterFactory());
		itemProviders.addAdapterFactory(new LibraryItemProviderAdapterFactory());
		itemProviders.addAdapterFactory(new ReflectiveItemProviderAdapterFactory());
		return itemProviders;
	}

	/**
	 * The validators of the model's classes.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static ValidatorRegistry createValidators() {
		return ModelRules.registry(LibraryPackage.eINSTANCE);
	}

}
