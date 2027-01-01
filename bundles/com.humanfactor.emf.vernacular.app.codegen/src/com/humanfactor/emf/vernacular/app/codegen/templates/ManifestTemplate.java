package com.humanfactor.emf.vernacular.app.codegen.templates;

import java.util.*;
import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.app.codegen.*;

public class ManifestTemplate
{
  protected static String nl;
  public static synchronized ManifestTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    ManifestTemplate result = new ManifestTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "Manifest-Version: 1.0" + NL + "Bundle-ManifestVersion: 2" + NL + "Bundle-Name: ";
  protected final String TEXT_2 = NL + "Bundle-SymbolicName: ";
  protected final String TEXT_3 = ";singleton:=true" + NL + "Bundle-Version: 1.0.0.qualifier" + NL + "Bundle-RequiredExecutionEnvironment: JavaSE-21" + NL + "Automatic-Module-Name: ";
  protected final String TEXT_4 = NL + "Export-Package: ";
  protected final String TEXT_5 = NL + "Require-Bundle: ";
  protected final String TEXT_6 = NL + "Bundle-ActivationPolicy: lazy";
  protected final String TEXT_7 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenModel genModel = (GenModel)argument;
    String pluginId = ApplicationNames.pluginId(genModel);
    List<String> required = new ArrayList<String>();
    required.add(genModel.getModelPluginID());
    if (ApplicationNames.itemProviders(genModel) == ApplicationNames.ItemProviders.GENERATED && !required.contains(genModel.getEditPluginID())) required.add(genModel.getEditPluginID());
    if (ApplicationNames.validation(genModel) == ApplicationNames.Validation.GENERATED) required.add(ApplicationNames.validationPluginId(genModel));
    required.add("com.humanfactor.emf.vernacular.app.ui;bundle-version=\"[0.1.0,1.0.0)\"");
    if (ApplicationNames.cdo(genModel)) required.add("com.humanfactor.emf.vernacular.cdo.ui;bundle-version=\"[0.1.0,1.0.0)\"");
    if (ApplicationNames.validation(genModel) != ApplicationNames.Validation.NONE) required.add("com.humanfactor.emf.vernacular.validation.ui;bundle-version=\"[0.1.0,1.0.0)\"");
    required.add("org.eclipse.ui");
    required.add("org.eclipse.core.runtime");
    required.add("org.eclipse.equinox.app");
    stringBuffer.append(TEXT_1);
    stringBuffer.append(ApplicationNames.applicationName(genModel));
    stringBuffer.append(TEXT_2);
    stringBuffer.append(pluginId);
    stringBuffer.append(TEXT_3);
    stringBuffer.append(pluginId);
    stringBuffer.append(TEXT_4);
    stringBuffer.append(ApplicationNames.packageName(genModel));
    stringBuffer.append(TEXT_5);
    stringBuffer.append(String.join(",\n ", required));
    stringBuffer.append(TEXT_6);
    stringBuffer.append(TEXT_7);
    return stringBuffer.toString();
  }
}
