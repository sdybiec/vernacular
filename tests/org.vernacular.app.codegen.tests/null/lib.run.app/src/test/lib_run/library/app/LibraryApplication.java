/**
 * Test model.
 */
package test.lib_run.library.app;

import java.util.List;

import org.vernacular.app.ui.ModelApplication;
import org.vernacular.app.ui.ModelWorkbenchAdvisor;

/**
 * <!-- begin-user-doc -->
 * Library: an application for one library file at a time.
 * <!-- end-user-doc -->
 * @generated
 */
public class LibraryApplication extends ModelApplication {
	/**
	 * The application's id, as {@code -application} takes it.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static final String ID = "lib.run.app.application";

	/**
	 * The application's name, shown in its window title.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static final String NAME = "Library";

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected ModelWorkbenchAdvisor createAdvisor() {
		return new ModelWorkbenchAdvisor(LibraryModel.getDocument(), NAME, LibraryPerspective.ID,
				List.of(LibraryModel.EXTENSION));
	}

}
