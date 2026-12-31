/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui;

import java.util.List;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.gef.Tool;
import org.eclipse.gef.palette.ConnectionCreationToolEntry;
import org.eclipse.gef.palette.CreationToolEntry;
import org.eclipse.gef.palette.MarqueeToolEntry;
import org.eclipse.gef.palette.PaletteDrawer;
import org.eclipse.gef.palette.PaletteGroup;
import org.eclipse.gef.palette.PaletteRoot;
import org.eclipse.gef.palette.SelectionToolEntry;
import org.eclipse.gef.requests.CreationFactory;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.diagram.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.EdgeDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.ui.MenuImages;
import com.humanfactor.emf.vernacular.edit.ui.ModelImages;

/**
 * A diagram's palette: the selection and marquee tools, an Objects drawer with
 * a tool for each node whose objects can be created, and a Lines drawer with a
 * tool for each edge that can connect nodes. A tool has the name and icon that the
 * diagram gives it, or else its class's or reference's.
 */
final class DiagramPalette {

	/** The Objects drawer's label. */
	static final String OBJECTS = Messages.DiagramPalette_objects;
	/** The Lines drawer's label. */
	static final String LINES = Messages.DiagramPalette_lines;

	private DiagramPalette() {
	}

	static PaletteRoot create(DiagramPane pane, DiagramDefinition diagram, AdapterFactory labels) {
		PaletteRoot root = new PaletteRoot();
		PaletteGroup tools = new PaletteGroup(Messages.DiagramPalette_tools);
		SelectionToolEntry select = new SelectionToolEntry();
		tools.add(select);
		tools.add(new MarqueeToolEntry());
		root.add(tools);
		root.setDefaultEntry(select);
		List<NodeDefinition> nodes = diagram.creationTools();
		if (!nodes.isEmpty()) {
			PaletteDrawer drawer = new PaletteDrawer(OBJECTS);
			for (NodeDefinition node : nodes) {
				EClass eClass = node.objectClass();
				EReference reference = node.creationReference();
				String name = DisplayNames.name(eClass);
				boolean repeated = nodes.stream().filter(other -> other.objectClass() == eClass).count() > 1;
				String owner = DisplayNames.name(reference.getEContainingClass());
				ImageDescriptor icon = node.toolImage() != null ? MenuImages.descriptor(node.toolImage())
						: icon(labels, eClass);
				drawer.add(new CreationToolEntry(node.toolLabel() != null ? node.toolLabel() : repeated
						? NLS.bind(Messages.DiagramPalette_nodeIn, name, owner) : name,
						NLS.bind(Messages.DiagramPalette_createsNode, new Object[] { name, owner,
								DisplayNames.name(reference) }),
						factory(node), icon, icon) {
					@Override
					public Tool createTool() {
						Tool tool = new DiagramTools.NodeTool(pane, node, factory(node));
						tool.setProperties(getToolProperties());
						return tool;
					}
				});
			}
			root.add(drawer);
		}
		List<EdgeDefinition> edges = diagram.connectionTools();
		if (!edges.isEmpty()) {
			PaletteDrawer drawer = new PaletteDrawer(LINES);
			for (EdgeDefinition edge : edges) {
				String source = DisplayNames.name(edge.source());
				String reference = DisplayNames.name(edge.reference());
				boolean repeated = edges.stream()
						.filter(other -> DisplayNames.name(other.reference()).equals(reference)).count() > 1;
				ImageDescriptor icon = MenuImages.descriptor(edge.toolImage());
				String name = edge.toolLabel() != null ? edge.toolLabel() : repeated
						? NLS.bind(Messages.DiagramPalette_lineOf, source, reference) : reference;
				drawer.add(new ConnectionCreationToolEntry(name,
						NLS.bind(Messages.DiagramPalette_connects, source, reference),
						factory(edge), icon, icon) {
					@Override
					public Tool createTool() {
						Tool tool = new DiagramTools.LineTool(pane, edge, name, factory(edge));
						tool.setProperties(getToolProperties());
						return tool;
					}
				});
			}
			root.add(drawer);
		}
		return root;
	}

	private static CreationFactory factory(Object definition) {
		return new CreationFactory() {
			@Override
			public Object getNewObject() {
				return definition;
			}

			@Override
			public Object getObjectType() {
				return definition;
			}
		};
	}

	private static ImageDescriptor icon(AdapterFactory labels, EClass eClass) {
		try {
			Object prototype = EcoreUtil.create(eClass);
			Object image = labels.adapt(prototype, IItemLabelProvider.class) instanceof IItemLabelProvider provider
					? provider.getImage(prototype)
					: null;
			return ModelImages.descriptor(image);
		} catch (RuntimeException e) {
			return null; // a class whose objects can't be made outside a model has no icon here
		}
	}

	
}
