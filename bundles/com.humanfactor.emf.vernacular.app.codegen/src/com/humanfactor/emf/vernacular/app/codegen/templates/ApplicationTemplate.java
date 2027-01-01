package com.humanfactor.emf.vernacular.app.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.app.codegen.*;

public class ApplicationTemplate
{
  protected static String nl;
  public static synchronized ApplicationTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    ApplicationTemplate result = new ApplicationTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "/**" + NL + " * ";
  protected final String TEXT_2 = NL + " */";
  protected final String TEXT_3 = NL + "package ";
  protected final String TEXT_4 = ";" + NL;
  protected final String TEXT_5 = NL + NL + "/**" + NL + " * <!-- begin-user-doc -->" + NL + " * ";
  protected final String TEXT_6 = ": an application for one ";
  protected final String TEXT_7 = " file at a time." + NL + " * <!-- end-user-doc -->" + NL + " * @generated" + NL + " */" + NL + "public class ";
  protected final String TEXT_8 = " extends ModelApplication" + NL + "{" + NL + "\t/**" + NL + "\t * The application's id, as {@code -application} takes it." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static final String ID = \"";
  protected final String TEXT_9 = "\";" + NL + "" + NL + "\t/**" + NL + "\t * The application's name, shown in its window title." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static final String NAME = \"";
  protected final String TEXT_10 = "\";" + NL + "" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\t@Override" + NL + "\tprotected ModelWorkbenchAdvisor createAdvisor()" + NL + "\t{";
  protected final String TEXT_11 = NL + "\t\tModelWorkbenchAdvisor advisor = new ModelWorkbenchAdvisor(";
  protected final String TEXT_12 = ".getDocument(), NAME," + NL + "\t\t\t\t";
  protected final String TEXT_13 = ".ID, List.of(";
  protected final String TEXT_14 = ".EXTENSION));";
  protected final String TEXT_15 = NL + "\t\t// Commit, Update and Sync, for local copies of models on a CDO server." + NL + "\t\tOfflineActions.install(advisor);";
  protected final String TEXT_16 = NL + "\t\t// Models shared on a CDO server." + NL + "\t\tSharedModels.install(advisor);" + NL + "\t\treturn advisor;";
  protected final String TEXT_17 = NL + "\t\treturn new ModelWorkbenchAdvisor(";
  protected final String TEXT_18 = ".getDocument(), NAME, ";
  protected final String TEXT_19 = ".ID," + NL + "\t\t\t\tList.of(";
  protected final String TEXT_20 = NL + "\t}" + NL + "" + NL + "}";
  protected final String TEXT_21 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenModel genModel = (GenModel)argument;
    String className = ApplicationNames.applicationClassName(genModel);
    String modelClass = ApplicationNames.modelClassName(genModel);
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
    genModel.addImport("java.util.List");
    genModel.addImport("com.humanfactor.emf.vernacular.app.ui.ModelApplication");
    genModel.addImport("com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor");
    if (ApplicationNames.offline(genModel)) genModel.addImport("com.humanfactor.emf.vernacular.app.ui.OfflineActions");
    if (ApplicationNames.cdo(genModel)) genModel.addImport("com.humanfactor.emf.vernacular.cdo.ui.SharedModels");
    stringBuffer.append(TEXT_5);
    stringBuffer.append(ApplicationNames.applicationName(genModel));
    stringBuffer.append(TEXT_6);
    stringBuffer.append(ApplicationNames.rootClass(genModel).getFormattedName().toLowerCase());
    stringBuffer.append(TEXT_7);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_8);
    stringBuffer.append(ApplicationNames.applicationId(genModel));
    stringBuffer.append(TEXT_9);
    stringBuffer.append(ApplicationNames.applicationName(genModel));
    stringBuffer.append(TEXT_10);
    if (ApplicationNames.cdo(genModel)) {
    stringBuffer.append(TEXT_11);
    stringBuffer.append(modelClass);
    stringBuffer.append(TEXT_12);
    stringBuffer.append(ApplicationNames.perspectiveClassName(genModel));
    stringBuffer.append(TEXT_13);
    stringBuffer.append(modelClass);
    stringBuffer.append(TEXT_14);
    if (ApplicationNames.offline(genModel)) {
    stringBuffer.append(TEXT_15);
    }
    stringBuffer.append(TEXT_16);
    } else {
    stringBuffer.append(TEXT_17);
    stringBuffer.append(modelClass);
    stringBuffer.append(TEXT_18);
    stringBuffer.append(ApplicationNames.perspectiveClassName(genModel));
    stringBuffer.append(TEXT_19);
    stringBuffer.append(modelClass);
    stringBuffer.append(TEXT_14);
    }
    stringBuffer.append(TEXT_20);
    genModel.emitSortedImports();
    stringBuffer.append(TEXT_21);
    return stringBuffer.toString();
  }
}
