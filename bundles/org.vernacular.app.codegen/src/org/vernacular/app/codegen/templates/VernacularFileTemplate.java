package org.vernacular.app.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;
import org.vernacular.app.codegen.*;

public class VernacularFileTemplate
{
  protected static String nl;
  public static synchronized VernacularFileTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    VernacularFileTemplate result = new VernacularFileTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" + NL + "<vernacular:VernacularModel xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\"" + NL + "    xmlns:vernacular=\"http://www.vernacular.org/file/1.0\"" + NL + "    packageURI=\"";
  protected final String TEXT_2 = "\"";
  protected final String TEXT_3 = " modelVersion=\"";
  protected final String TEXT_4 = "/>";
  protected final String TEXT_5 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenPackage genPackage = (GenPackage)argument;
    String version = ApplicationNames.modelVersion(genPackage);
    stringBuffer.append(TEXT_1);
    stringBuffer.append(ApplicationNames.xml(ApplicationNames.presentationPackageURI(genPackage)));
    stringBuffer.append(TEXT_2);
    if (version != null) {
    stringBuffer.append(TEXT_3);
    stringBuffer.append(version);
    stringBuffer.append(TEXT_2);
    }
    stringBuffer.append(TEXT_4);
    stringBuffer.append(TEXT_5);
    return stringBuffer.toString();
  }
}
