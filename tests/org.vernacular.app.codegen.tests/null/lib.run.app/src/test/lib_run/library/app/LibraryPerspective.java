/**
 * Test model.
 */
package test.lib_run.library.app;

import java.util.List;

import org.eclipse.ui.IPageLayout;

import org.vernacular.app.ui.ModelPerspective;

import org.vernacular.validation.ui.ProblemsView;

/**
 * <!-- begin-user-doc -->
 * The Library perspective: the navigator on the left, editors above and
 * the Problems view below.
 * <!-- end-user-doc -->
 * @generated
 */
public class LibraryPerspective extends ModelPerspective {
	/**
	 * The perspective's id.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static final String ID = "lib.run.app.perspective";

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected String getNavigatorId() {
		return LibraryNavigator.ID;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected List<String> getBottomViewIds() {
		return List.of(ProblemsView.ID, IPageLayout.ID_PROP_SHEET);
	}

}
