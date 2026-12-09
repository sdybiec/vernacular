/**
 * Test model.
 */
package test.lib_run.library.app;

import org.eclipse.swt.widgets.Composite;

import org.vernacular.app.ModelDocument;

import org.vernacular.app.ui.ModelNavigator;

/**
 * <!-- begin-user-doc -->
 * The Library navigator: a tab per bounded context, declared by
 * {@code navigator} annotations on the root class.
 * <!-- end-user-doc -->
 * @generated
 */
public class LibraryNavigator extends ModelNavigator {
	/**
	 * The view's id.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static final String ID = "lib.run.app.navigator";

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected ModelDocument getDocument() {
		return LibraryModel.getDocument();
	}

	/**
	 * Lists open in table editors.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void createPartControl(Composite parent) {
		super.createPartControl(parent);
		setListsOpenInTables(true);
	}

}
