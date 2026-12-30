package com.humanfactor.emf.vernacular.app.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.app.codegen.*;

public class PluginXmlTemplate
{
  protected static String nl;
  public static synchronized PluginXmlTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    PluginXmlTemplate result = new PluginXmlTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" + NL + "<?eclipse version=\"3.4\"?>" + NL + "<plugin>" + NL + "   <extension id=\"application\" point=\"org.eclipse.core.runtime.applications\">" + NL + "      <application>" + NL + "         <run class=\"";
  protected final String TEXT_2 = ".";
  protected final String TEXT_3 = "\"/>" + NL + "      </application>" + NL + "   </extension>" + NL + "   <extension id=\"product\" point=\"org.eclipse.core.runtime.products\">" + NL + "      <product" + NL + "            application=\"";
  protected final String TEXT_4 = "\"" + NL + "            name=\"";
  protected final String TEXT_5 = "\">" + NL + "         <property" + NL + "               name=\"cssTheme\"" + NL + "               value=\"org.eclipse.e4.ui.css.theme.e4_default\"/>" + NL + "      </product>" + NL + "   </extension>" + NL + "   <extension point=\"org.eclipse.ui.perspectives\">" + NL + "      <perspective" + NL + "            id=\"";
  protected final String TEXT_6 = "\"" + NL + "            class=\"";
  protected final String TEXT_7 = "\"/>" + NL + "   </extension>" + NL + "   <extension point=\"org.eclipse.ui.views\">" + NL + "      <view" + NL + "            id=\"";
  protected final String TEXT_8 = "\"/>" + NL + "   </extension>" + NL + "</plugin>";
  protected final String TEXT_9 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenModel genModel = (GenModel)argument;
    String packageName = ApplicationNames.packageName(genModel);
    String name = ApplicationNames.applicationName(genModel);
    stringBuffer.append(TEXT_1);
    stringBuffer.append(packageName);
    stringBuffer.append(TEXT_2);
    stringBuffer.append(ApplicationNames.applicationClassName(genModel));
    stringBuffer.append(TEXT_3);
    stringBuffer.append(ApplicationNames.applicationId(genModel));
    stringBuffer.append(TEXT_4);
    stringBuffer.append(name);
    stringBuffer.append(TEXT_5);
    stringBuffer.append(ApplicationNames.perspectiveId(genModel));
    stringBuffer.append(TEXT_4);
    stringBuffer.append(name);
    stringBuffer.append(TEXT_6);
    stringBuffer.append(packageName);
    stringBuffer.append(TEXT_2);
    stringBuffer.append(ApplicationNames.perspectiveClassName(genModel));
    stringBuffer.append(TEXT_7);
    stringBuffer.append(ApplicationNames.navigatorId(genModel));
    stringBuffer.append(TEXT_4);
    stringBuffer.append(ApplicationNames.rootClass(genModel).getFormattedName());
    stringBuffer.append(TEXT_6);
    stringBuffer.append(packageName);
    stringBuffer.append(TEXT_2);
    stringBuffer.append(ApplicationNames.navigatorClassName(genModel));
    stringBuffer.append(TEXT_8);
    stringBuffer.append(TEXT_9);
    return stringBuffer.toString();
  }
}
