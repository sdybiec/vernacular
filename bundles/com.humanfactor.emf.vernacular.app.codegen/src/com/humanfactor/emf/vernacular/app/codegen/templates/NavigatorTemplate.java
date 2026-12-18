package com.humanfactor.emf.vernacular.app.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.app.codegen.*;

public class NavigatorTemplate
{
  protected static String nl;
  public static synchronized NavigatorTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    NavigatorTemplate result = new NavigatorTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "/**" + NL + " * ";
  protected final String TEXT_2 = NL + " */";
  protected final String TEXT_3 = NL + "package ";
  protected final String TEXT_4 = ";" + NL;
  protected final String TEXT_5 = NL + NL + "/**" + NL + " * <!-- begin-user-doc -->" + NL + " * The ";
  protected final String TEXT_6 = " navigator: a tab per bounded context, declared by" + NL + " * {@code navigator} annotations on the root class." + NL + " * <!-- end-user-doc -->" + NL + " * @generated" + NL + " */" + NL + "public class ";
  protected final String TEXT_7 = " extends ModelNavigator" + NL + "{" + NL + "\t/**" + NL + "\t * The view's id." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static final String ID = \"";
  protected final String TEXT_8 = "\";" + NL + "" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\t@Override" + NL + "\tprotected ModelDocument getDocument()" + NL + "\t{" + NL + "\t\treturn ";
  protected final String TEXT_9 = ".getDocument();" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\t@Override" + NL + "\tprotected Initialization getInitialization()" + NL + "\t{" + NL + "\t\treturn ";
  protected final String TEXT_10 = ".createInitialization();" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * Lists open in table editors." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\t@Override" + NL + "\tpublic void createPartControl(Composite parent)" + NL + "\t{" + NL + "\t\tsuper.createPartControl(parent);" + NL + "\t\tsetListsOpenInTables(true);" + NL + "\t}" + NL + "" + NL + "}";
  protected final String TEXT_11 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenModel genModel = (GenModel)argument;
    String className = ApplicationNames.navigatorClassName(genModel);
    {GenBase copyrightHolder = argument instanceof GenBase ? (GenBase)argument : null;
    if (copyrightHolder != null && copyrightHolder.hasCopyright()) {
    stringBuffer.append(TEXT_1);
    stringBuffer.append(copyrightHolder.getCopyright(copyrightHolder.getGenModel().getIndentation(stringBuffer)));
    stringBuffer.append(TEXT_2);
    }}
    stringBuffer.append(TEXT_3);
    stringBuffer.append(ApplicationNames.packageName(genModel));
    stringBuffer.append(TEXT_4);
    genModel.markImportLocation(stringBuffer);
    genModel.addImport("org.eclipse.swt.widgets.Composite");
    genModel.addImport("com.humanfactor.emf.vernacular.app.ModelDocument");
    genModel.addImport("com.humanfactor.emf.vernacular.app.ui.ModelNavigator");
    genModel.addImport("com.humanfactor.emf.vernacular.edit.init.Initialization");
    stringBuffer.append(TEXT_5);
    stringBuffer.append(ApplicationNames.applicationName(genModel));
    stringBuffer.append(TEXT_6);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_7);
    stringBuffer.append(ApplicationNames.navigatorId(genModel));
    stringBuffer.append(TEXT_8);
    stringBuffer.append(ApplicationNames.modelClassName(genModel));
    stringBuffer.append(TEXT_9);
    stringBuffer.append(ApplicationNames.customizationClassName(genModel));
    stringBuffer.append(TEXT_10);
    genModel.emitSortedImports();
    stringBuffer.append(TEXT_11);
    return stringBuffer.toString();
  }
}
