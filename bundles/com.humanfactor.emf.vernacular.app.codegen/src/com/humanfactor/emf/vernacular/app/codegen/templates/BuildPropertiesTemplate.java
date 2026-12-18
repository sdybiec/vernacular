package com.humanfactor.emf.vernacular.app.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;

public class BuildPropertiesTemplate
{
  protected static String nl;
  public static synchronized BuildPropertiesTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    BuildPropertiesTemplate result = new BuildPropertiesTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "source.. = src/" + NL + "output.. = bin/" + NL + "bin.includes = META-INF/,\\" + NL + "               .,\\" + NL + "               plugin.xml,\\" + NL + "               model/";
  protected final String TEXT_2 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    stringBuffer.append(TEXT_1);
    stringBuffer.append(TEXT_2);
    return stringBuffer.toString();
  }
}
