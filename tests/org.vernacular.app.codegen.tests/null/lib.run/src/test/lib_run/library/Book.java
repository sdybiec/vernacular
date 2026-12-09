/**
 * Test model.
 */
package test.lib_run.library;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Book</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link test.lib_run.library.Book#getTitle <em>Title</em>}</li>
 *   <li>{@link test.lib_run.library.Book#getAuthor <em>Author</em>}</li>
 * </ul>
 *
 * @see test.lib_run.library.LibraryPackage#getBook()
 * @model
 * @generated
 */
public interface Book extends EObject {
	/**
	 * Returns the value of the '<em><b>Title</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Title</em>' attribute.
	 * @see #setTitle(String)
	 * @see test.lib_run.library.LibraryPackage#getBook_Title()
	 * @model annotation="http://www.vernacular.org/validation notBlank='true'"
	 * @generated
	 */
	String getTitle();

	/**
	 * Sets the value of the '{@link test.lib_run.library.Book#getTitle <em>Title</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Title</em>' attribute.
	 * @see #getTitle()
	 * @generated
	 */
	void setTitle(String value);

	/**
	 * Returns the value of the '<em><b>Author</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Author</em>' reference.
	 * @see #setAuthor(Writer)
	 * @see test.lib_run.library.LibraryPackage#getBook_Author()
	 * @model
	 * @generated
	 */
	Writer getAuthor();

	/**
	 * Sets the value of the '{@link test.lib_run.library.Book#getAuthor <em>Author</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Author</em>' reference.
	 * @see #getAuthor()
	 * @generated
	 */
	void setAuthor(Writer value);

} // Book
