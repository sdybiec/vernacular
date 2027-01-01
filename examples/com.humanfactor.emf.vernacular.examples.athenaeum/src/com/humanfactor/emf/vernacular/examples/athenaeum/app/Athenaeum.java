/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.app;

import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.policy.CopyPolicy;
import com.humanfactor.emf.vernacular.edit.policy.DropPolicy.Drop;
import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Work;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage;
import com.humanfactor.emf.vernacular.expression.ModelTexts;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.Rule;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.fix.Fix;

/**
 * The application's one document, and what its model files can't say: what day a
 * loan starts and ends, what may be chosen for one, and what dropping and copying do.
 */
public final class Athenaeum {

	/** The model's file extension. */
	public static final String EXTENSION = "athenaeum";

	/** How long a loan is, in days. */
	public static final int LOAN_DAYS = 21;

	private static final String MODEL = "/com.humanfactor.emf.vernacular.examples.athenaeum.model/model/";

	private static final List<EPackage> PACKAGES = List.of(PeoplePackage.eINSTANCE, CatalogPackage.eINSTANCE,
			CirculationPackage.eINSTANCE, AthenaeumPackage.eINSTANCE);

	private static ModelDocument document;

	private Athenaeum() {
	}

	/**
	 * A new loan starts today, for a copy of its branch that can be lent, to
	 * somebody who may borrow. New borrowers and employees join today.
	 */
	public static Behavior createBehavior() {
		return Behavior.create()
				.initial(PeoplePackage.Literals.BORROWER__JOINED, (borrower, library) -> LocalDate.now())
				.initial(PeoplePackage.Literals.EMPLOYEE__HIRED, (employee, library) -> LocalDate.now())
				.initial(CirculationPackage.Literals.LOAN__BORROWED, (loan, branch) -> LocalDate.now())
				.initial(CirculationPackage.Literals.LOAN__DUE, (loan, branch) -> LocalDate.now().plusDays(LOAN_DAYS))
				.choices(PeoplePackage.Literals.EMPLOYEE__MANAGER,
						(employee, offered) -> offered.stream().filter(each -> each != employee).toList())
				.choices(CirculationPackage.Literals.LOAN__BORROWER, (loan, offered) -> offered.stream()
						.filter(each -> !(each instanceof Borrower borrower && borrower.isBlocked())
								|| each == ((Loan) loan).getBorrower())
						.toList())
				.choices(CirculationPackage.Literals.LOAN__COPY, (loan, offered) -> offered.stream()
						.filter(each -> !(each instanceof Copy copy) || canLend(copy, (Loan) loan)).toList());
	}

	private static boolean canLend(Copy copy, Loan loan) {
		return copy == loan.getCopy() || !copy.isOnLoan() && copy.getWork() != null && !copy.getWork().isReferenceOnly()
				&& Behavior.parentOf(loan) == copy.eContainer();
	}

	/**
	 * The rules the packages declare, and one that needs to count days: a loan
	 * isn't due before it was borrowed. Its fix gives it the usual time.
	 */
	public static ValidatorRegistry createRules() {
		return ModelRules.registry(PACKAGES.toArray(EPackage[]::new))
				.register(ClassValidator.of(CirculationPackage.Literals.LOAN,
						Rule.<Loan>of("circulation.Loan.dueAfterBorrowed", (loan, problems) -> {
							LocalDate borrowed = loan.getBorrowed();
							if (borrowed != null && loan.getDue() != null && loan.getDue().isBefore(borrowed)) {
								problems.error(text("dueAfterBorrowed"), CirculationPackage.Literals.LOAN__DUE,
										Fix.set(text("makeItDue", LOAN_DAYS), loan,
												CirculationPackage.Literals.LOAN__DUE, borrowed.plusDays(LOAN_DAYS)));
							}
						})));
	}

	/** A text of {@code circulation.properties}, in the user's language. */
	private static String text(String key, Object... values) {
		String text = ModelTexts.get(CirculationPackage.eINSTANCE, "%" + key);
		return text == null ? key : MessageFormat.format(text, values);
	}

	/**
	 * Return and Renew for loans; the other actions are in the model files. A
	 * work dropped on a reading list is added to it, and one dropped on a writer
	 * becomes theirs. A copied card or book has no number, since that names one.
	 */
	public static Interaction createInteraction() {
		return Interaction.fromAnnotations()
				.action(ObjectAction.on(CirculationPackage.Literals.LOAN, "return", "Return")
						.enabledWhen(Athenaeum::whyNotOut)
						.command((domain, loan) -> SetCommand.create(domain, loan,
								CirculationPackage.Literals.LOAN__RETURNED, LocalDate.now())))
				.action(ObjectAction.on(CirculationPackage.Literals.LOAN, "renew", "Renew")
						.enabledWhen(Athenaeum::whyNotOut)
						.command((domain, loan) -> SetCommand.create(domain, loan, CirculationPackage.Literals.LOAN__DUE,
								LocalDate.now().plusDays(LOAN_DAYS))))
				.drop(CatalogPackage.Literals.READING_LIST, request -> works(request.objects())
						? Drop.link(addToList(request.domain(), request.target(), request.objects())) : null)
				.drop(CatalogPackage.Literals.WRITER, request -> works(request.objects())
						? Drop.link(each(request.objects(), "Change Writer of %d Works", work -> SetCommand.create(
								request.domain(), work, CatalogPackage.Literals.WORK__WRITER, request.target()))) : null)
				.copy(PeoplePackage.Literals.BORROWER, CopyPolicy.clearing(PeoplePackage.Literals.BORROWER__CARD_NUMBER))
				.copy(CirculationPackage.Literals.COPY, CopyPolicy.clearing(CirculationPackage.Literals.COPY__BARCODE));
	}

	private static String whyNotOut(List<EObject> loans) {
		return loans.stream().allMatch(loan -> ((Loan) loan).getReturned() == null) ? null : "Already returned";
	}

	private static boolean works(List<EObject> objects) {
		return objects.stream().allMatch(Work.class::isInstance);
	}

	private static Command addToList(EditingDomain domain, EObject list, List<EObject> works) {
		return each(works, "Add %d Works to List", work -> {
			EStructuralFeature feature = work instanceof Book ? CatalogPackage.Literals.READING_LIST__BOOKS
					: CatalogPackage.Literals.READING_LIST__RECORDINGS;
			return AddCommand.create(domain, list, feature, work);
		});
	}

	/** One command, which the editing domain labels, or one for each object with a label of its own. */
	private static Command each(List<EObject> objects, String label, java.util.function.Function<EObject, Command> command) {
		if (objects.size() == 1) {
			return command.apply(objects.get(0));
		}
		CompoundCommand all = new CompoundCommand(label.formatted(objects.size()));
		objects.forEach(object -> all.append(command.apply(object)));
		return all;
	}

	/** The application's document, shared by the navigator, editors and actions. */
	public static synchronized ModelDocument getDocument() {
		if (document == null) {
			document = createDocument();
		}
		return document;
	}

	/** A document as the application's, which the caller closes. */
	public static ModelDocument createDocument() {
		for (EPackage ePackage : PACKAGES) {
			VernacularFiles.load(ePackage, URI.createPlatformPluginURI(MODEL + ePackage.getName() + ".vernacular", true));
		}
		ModelDocument created = new ModelDocument(AthenaeumPackage.Literals.LIBRARY, new PresentationAdapterFactory(
				new ReflectiveItemProviderAdapterFactory(), Presentation.fromAnnotations()), DeletionRules.fromAnnotations());
		created.enableValidation(new VernacularValidator(createRules()));
		created.setBehavior(createBehavior());
		created.setInteraction(createInteraction());
		return created;
	}
}
