/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.expressions.IEvaluationContext;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExecutableExtension;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.osgi.util.NLS;
import org.eclipse.ui.ISources;
import org.eclipse.ui.handlers.HandlerUtil;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;

/**
 * Runs an {@link ObjectAction} as an Eclipse command, so it can have a key
 * binding and a place in the main menu or toolbar.
 * <p>
 * The action is named by its id, either after the class in {@code plugin.xml}
 * ({@code class="com.humanfactor.emf.vernacular.edit.ui.ObjectActionHandler:check-out"}),
 * which also lets the command follow the action's enablement, or by the
 * command's {@value #ACTION_ID} parameter, which is checked when the command
 * runs. The action runs on the active part's selection, through the part's
 * editing domain ({@link IEditingDomainProvider}) and its {@link Interaction}
 * (the part's adapter, or {@link Interaction#fromAnnotations()}), as one
 * undoable command.
 */
public class ObjectActionHandler extends AbstractHandler implements IExecutableExtension {

	/** The command parameter that names the action, when the handler doesn't. */
	public static final String ACTION_ID = "com.humanfactor.emf.vernacular.edit.ui.objectAction";

	private String actionId;

	public ObjectActionHandler() {
	}

	/** A handler for one action. */
	public ObjectActionHandler(String actionId) {
		this.actionId = actionId;
	}

	/** The action's id given to the handler, or {@code null}. */
	public String getActionId() {
		return actionId;
	}

	@Override
	public void setInitializationData(IConfigurationElement config, String propertyName, Object data) {
		if (data instanceof String id && !id.isBlank()) {
			actionId = id.trim();
		}
	}

	@Override
	public void setEnabled(Object evaluationContext) {
		if (!(evaluationContext instanceof IEvaluationContext context)) {
			setBaseEnabled(false);
			return;
		}
		Target target = target(context.getVariable(ISources.ACTIVE_PART_NAME),
				context.getVariable(ISources.ACTIVE_CURRENT_SELECTION_NAME));
		if (actionId == null) {
			// Named by the command's parameter: only checked when it runs.
			setBaseEnabled(target != null);
		} else {
			setBaseEnabled(target != null && target.whyNot(actionId) == null);
		}
	}

	@Override
	public Object execute(ExecutionEvent event) {
		String id = actionId != null ? actionId : event.getParameter(ACTION_ID);
		Target target = target(HandlerUtil.getVariable(event, ISources.ACTIVE_PART_NAME),
				HandlerUtil.getVariable(event, ISources.ACTIVE_CURRENT_SELECTION_NAME));
		if (id != null && target != null && target.whyNot(id) == null) {
			ObjectAction action = target.interaction().getAction(id, target.objects());
			if (!action.changesModel()) {
				action.perform(target.domain(), target.objects());
			} else if (action.needsArguments()) {
				List<Object> arguments = OperationArgumentsDialog.ask(HandlerUtil.getActiveShell(event), action,
						target.objects().get(0), target.domain());
				if (arguments != null) {
					ModelAccess.of(target.domain())
							.execute(action.createCommand(target.domain(), target.objects(), arguments));
				}
			} else {
				ModelAccess.of(target.domain()).execute(action.createCommand(target.domain(), target.objects()));
			}
		}
		return null;
	}

	/**
	 * What an action would run on: the part's editing domain and interaction,
	 * and the selected objects; {@code null} if the part has no domain or
	 * nothing but model objects is selected.
	 */
	static Target target(Object part, Object selection) {
		IEditingDomainProvider provider = Adapters.adapt(part, IEditingDomainProvider.class);
		EditingDomain domain = provider == null ? null : provider.getEditingDomain();
		if (domain == null || !(selection instanceof IStructuredSelection structured) || structured.isEmpty()) {
			return null;
		}
		List<EObject> objects = new ArrayList<>();
		for (Object element : structured) {
			if (!(element instanceof EObject object)) {
				return null;
			}
			objects.add(object);
		}
		Interaction interaction = Adapters.adapt(part, Interaction.class);
		return new Target(domain, interaction != null ? interaction : Interaction.fromAnnotations(), objects);
	}

	/** The reason the action can't run on a selection, or {@code null} if it can. */
	public static String whyNot(String actionId, Object part, ISelection selection) {
		Target target = target(part, selection);
		return target == null ? Messages.ObjectActionHandler_nothingToRunItOn : target.whyNot(actionId);
	}

	record Target(EditingDomain domain, Interaction interaction, List<EObject> objects) {

		String whyNot(String id) {
			ObjectAction action = interaction.getAction(id, objects);
			if (action == null) {
				return Messages.ObjectActionHandler_notOfferedForThisSelection;
			}
			if (action.changesModel()) {
				if (objects.stream().anyMatch(o -> o.eResource() != null && domain.isReadOnly(o.eResource()))) {
					return Messages.ObjectActionHandler_readOnly;
				}
				VernacularCommands commands = VernacularCommands.of(domain);
				for (EObject object : objects) {
					String refusal = commands == null ? null : commands.refusal(object);
					if (refusal != null) {
						return NLS.bind(Messages.ObjectActionHandler_refused, refusal);
					}
				}
			}
			return action.whyDisabled(objects);
		}
	}
}
