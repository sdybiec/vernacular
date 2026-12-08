package org.vernacular.validation.codegen.templates;

import java.util.*;
import org.eclipse.emf.codegen.ecore.genmodel.*;
import org.vernacular.validation.codegen.*;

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
  protected final String TEXT_2 = " Validation" + NL + "Bundle-SymbolicName: ";
  protected final String TEXT_3 = ";singleton:=true" + NL + "Bundle-Version: 1.0.0.qualifier" + NL + "Bundle-RequiredExecutionEnvironment: JavaSE-21" + NL + "Automatic-Module-Name: ";
  protected final String TEXT_4 = NL + "Export-Package: ";
  protected final String TEXT_5 = ",";
  protected final String TEXT_6 = NL + "Require-Bundle: ";
  protected final String TEXT_7 = ";visibility:=reexport," + NL + " org.vernacular.validation;bundle-version=\"[0.1.0,1.0.0)\";visibility:=reexport" + NL + "Bundle-ActivationPolicy: lazy";
  protected final String TEXT_8 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenModel genModel = (GenModel)argument;
    String pluginId = ValidationNames.pluginId(genModel);
    List<String> packages = new ArrayList<String>(); for (GenPackage genPackage : genModel.getAllGenPackagesWithClassifiers()) { if (!genPackage.getGenClasses().isEmpty()) packages.add(ValidationNames.packageName(genPackage)); }
    stringBuffer.append(TEXT_1);
    stringBuffer.append(genModel.getModelName());
    stringBuffer.append(TEXT_2);
    stringBuffer.append(pluginId);
    stringBuffer.append(TEXT_3);
    stringBuffer.append(pluginId);
    if (!packages.isEmpty()) {
    stringBuffer.append(TEXT_4);
    for (Iterator<String> i = packages.iterator(); i.hasNext();) { String name = i.next();
    stringBuffer.append(name);
    if (i.hasNext()) {
    stringBuffer.append(TEXT_5);
    }}
    }
    stringBuffer.append(TEXT_6);
    stringBuffer.append(genModel.getModelPluginID());
    stringBuffer.append(TEXT_7);
    stringBuffer.append(TEXT_8);
    return stringBuffer.toString();
  }
}
