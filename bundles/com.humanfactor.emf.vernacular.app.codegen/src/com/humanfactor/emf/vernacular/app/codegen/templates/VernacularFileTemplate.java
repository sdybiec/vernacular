package com.humanfactor.emf.vernacular.app.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.app.codegen.*;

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
  protected final String TEXT_1 = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" + NL + "<!--" + NL + "  The presentation of ";
  protected final String TEXT_2 = ", written out from the GenModel once and never" + NL + "  overwritten: change it here. Each class's label shows its label feature, its table lists the" + NL + "  features that have properties, and features with a property category go on wizard pages by" + NL + "  category. See the README's \"Where each customization goes\" for what else a class can declare." + NL + "-->" + NL + "<vernacular:VernacularModel xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\"" + NL + "    xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"" + NL + "    xmlns:vernacular=\"http://www.humanfactor.com/vernacular/file/1.0\"" + NL + "    packageURI=\"";
  protected final String TEXT_3 = "\"";
  protected final String TEXT_4 = " modelVersion=\"";
  protected final String TEXT_5 = ">";
  protected final String TEXT_6 = NL + "  <language name=\"";
  protected final String TEXT_7 = "\" label=\"";
  protected final String TEXT_8 = "\"/>";
  protected final String TEXT_9 = NL + "  <forms name=\"";
  protected final String TEXT_10 = "\">";
  protected final String TEXT_11 = NL + "    <wizard title=\"";
  protected final String TEXT_12 = NL + "      <features>";
  protected final String TEXT_13 = "</features>";
  protected final String TEXT_14 = NL + "    </wizard>";
  protected final String TEXT_15 = NL + "  </forms>";
  protected final String TEXT_16 = NL + "  <tables name=\"";
  protected final String TEXT_17 = "\">" + NL + "    <columns xsi:type=\"vernacular:LabelColumn\"/>";
  protected final String TEXT_18 = NL + "    <columns xsi:type=\"vernacular:FeatureColumn\" feature=\"";
  protected final String TEXT_19 = NL + "  </tables>";
  protected final String TEXT_20 = NL + "  <!-- An example preference, used by nothing yet, to show the form: it appears under" + NL + "       Window > Preferences, and a condition or label template reads it as $example." + NL + "       Rename it and use it, or delete it. -->" + NL + "  <preferences name=\"example\" type=\"boolean\" defaultValue=\"false\" label=\"Example setting\"/>" + NL + "</vernacular:VernacularModel>";
  protected final String TEXT_21 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenPackage genPackage = (GenPackage)argument;
    String version = ApplicationNames.modelVersion(genPackage);
    java.util.List<StarterFile.ClassEntry> entries = StarterFile.entries(genPackage);
    stringBuffer.append(TEXT_1);
    stringBuffer.append(genPackage.getEcorePackage().getName());
    stringBuffer.append(TEXT_2);
    stringBuffer.append(ApplicationNames.xml(ApplicationNames.presentationPackageURI(genPackage)));
    stringBuffer.append(TEXT_3);
    if (version != null) {
    stringBuffer.append(TEXT_4);
    stringBuffer.append(version);
    stringBuffer.append(TEXT_3);
    }
    stringBuffer.append(TEXT_5);
    for (StarterFile.ClassEntry entry : entries) {
    if (entry.label() != null) {
    stringBuffer.append(TEXT_6);
    stringBuffer.append(ApplicationNames.xml(entry.name()));
    stringBuffer.append(TEXT_7);
    stringBuffer.append(ApplicationNames.xml(entry.label()));
    stringBuffer.append(TEXT_8);
    }
    }
    for (StarterFile.ClassEntry entry : entries) {
    if (!entry.pages().isEmpty()) {
    stringBuffer.append(TEXT_9);
    stringBuffer.append(ApplicationNames.xml(entry.name()));
    stringBuffer.append(TEXT_10);
    for (StarterFile.Page page : entry.pages()) {
    stringBuffer.append(TEXT_11);
    stringBuffer.append(ApplicationNames.xml(page.title()));
    stringBuffer.append(TEXT_10);
    for (String feature : page.features()) {
    stringBuffer.append(TEXT_12);
    stringBuffer.append(ApplicationNames.xml(feature));
    stringBuffer.append(TEXT_13);
    }
    stringBuffer.append(TEXT_14);
    }
    stringBuffer.append(TEXT_15);
    }
    }
    for (StarterFile.ClassEntry entry : entries) {
    if (!entry.columns().isEmpty()) {
    stringBuffer.append(TEXT_16);
    stringBuffer.append(ApplicationNames.xml(entry.name()));
    stringBuffer.append(TEXT_17);
    for (String column : entry.columns()) {
    stringBuffer.append(TEXT_18);
    stringBuffer.append(ApplicationNames.xml(column));
    stringBuffer.append(TEXT_8);
    }
    stringBuffer.append(TEXT_19);
    }
    }
    stringBuffer.append(TEXT_20);
    stringBuffer.append(TEXT_21);
    return stringBuffer.toString();
  }
}
