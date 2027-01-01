package com.humanfactor.emf.vernacular.app.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.app.codegen.*;

public class ServerLaunchTemplate
{
  protected static String nl;
  public static synchronized ServerLaunchTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    ServerLaunchTemplate result = new ServerLaunchTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>" + NL + "<launchConfiguration type=\"org.eclipse.pde.ui.RuntimeWorkbench\">" + NL + "    <booleanAttribute key=\"askclear\" value=\"false\"/>" + NL + "    <booleanAttribute key=\"automaticAdd\" value=\"true\"/>" + NL + "    <booleanAttribute key=\"automaticValidate\" value=\"true\"/>" + NL + "    <booleanAttribute key=\"clearConfig\" value=\"true\"/>" + NL + "    <booleanAttribute key=\"clearws\" value=\"false\"/>" + NL + "    <booleanAttribute key=\"default\" value=\"true\"/>" + NL + "    <booleanAttribute key=\"includeOptional\" value=\"true\"/>" + NL + "    <booleanAttribute key=\"show_selected_only\" value=\"false\"/>" + NL + "    <booleanAttribute key=\"tracing\" value=\"false\"/>" + NL + "    <booleanAttribute key=\"useCustomFeatures\" value=\"false\"/>" + NL + "    <booleanAttribute key=\"useDefaultConfig\" value=\"true\"/>" + NL + "    <booleanAttribute key=\"useDefaultConfigArea\" value=\"true\"/>" + NL + "    <booleanAttribute key=\"useProduct\" value=\"false\"/>" + NL + "    <listAttribute key=\"org.eclipse.debug.ui.favoriteGroups\"><listEntry value=\"org.eclipse.debug.ui.launchGroup.debug\"/><listEntry value=\"org.eclipse.debug.ui.launchGroup.run\"/></listAttribute>" + NL + "    <stringAttribute key=\"application\" value=\"com.humanfactor.emf.vernacular.cdo.server.application\"/>" + NL + "    <stringAttribute key=\"checked\" value=\"[NONE]\"/>" + NL + "    <stringAttribute key=\"configLocation\" value=\"${workspace_loc}/.metadata/.plugins/org.eclipse.pde.core/";
  protected final String TEXT_2 = "\"/>" + NL + "    <stringAttribute key=\"location\" value=\"${workspace_loc}/.metadata/.plugins/org.eclipse.pde.core/";
  protected final String TEXT_3 = "/runtime\"/>" + NL + "    <stringAttribute key=\"org.eclipse.jdt.launching.JRE_CONTAINER\" value=\"org.eclipse.jdt.launching.JRE_CONTAINER/org.eclipse.jdt.internal.debug.ui.launcher.StandardVMType/JavaSE-21\"/>" + NL + "    <stringAttribute key=\"org.eclipse.jdt.launching.PROGRAM_ARGUMENTS\" value=\"-folder &quot;${workspace_loc}/.metadata/.plugins/";
  protected final String TEXT_4 = "/cdo-server&quot;\"/>" + NL + "    <stringAttribute key=\"org.eclipse.jdt.launching.VM_ARGUMENTS\" value=\"\"/>" + NL + "    <stringAttribute key=\"pde.version\" value=\"3.3\"/>" + NL + "</launchConfiguration>";
  protected final String TEXT_5 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenModel genModel = (GenModel)argument;
    String name = ApplicationNames.serverLaunchName(genModel);
    stringBuffer.append(TEXT_1);
    stringBuffer.append(name);
    stringBuffer.append(TEXT_2);
    stringBuffer.append(name);
    stringBuffer.append(TEXT_3);
    stringBuffer.append(ApplicationNames.pluginId(genModel));
    stringBuffer.append(TEXT_4);
    stringBuffer.append(TEXT_5);
    return stringBuffer.toString();
  }
}
