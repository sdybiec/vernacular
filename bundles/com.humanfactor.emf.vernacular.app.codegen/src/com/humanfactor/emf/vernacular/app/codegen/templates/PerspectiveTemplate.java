package com.humanfactor.emf.vernacular.app.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.app.codegen.*;

public class PerspectiveTemplate
{
  protected static String nl;
  public static synchronized PerspectiveTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    PerspectiveTemplate result = new PerspectiveTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "/**" + NL + " * ";
  protected final String TEXT_2 = NL + " */";
  protected final String TEXT_3 = NL + "package ";
  protected final String TEXT_4 = ";" + NL;
  protected final String TEXT_5 = NL + NL + "/**" + NL + " * <!-- begin-user-doc -->" + NL + " * The ";
  protected final String TEXT_6 = " perspective: the navigator on the left, editors above, and" + NL + " * ";
  protected final String TEXT_7 = "the Problems view, ";
  protected final String TEXT_8 = "the Properties view and the Form view below." + NL + " * <!-- end-user-doc -->" + NL + " * @generated" + NL + " */" + NL + "public class ";
  protected final String TEXT_9 = " extends ModelPerspective" + NL + "{" + NL + "\t/**" + NL + "\t * The perspective's id." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static final String ID = \"";
  protected final String TEXT_10 = "\";" + NL + "" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\t@Override" + NL + "\tprotected String getNavigatorId()" + NL + "\t{" + NL + "\t\treturn ";
  protected final String TEXT_11 = ".ID;" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\t@Override" + NL + "\tprotected List<String> getBottomViewIds()" + NL + "\t{" + NL + "\t\treturn List.of(";
  protected final String TEXT_12 = "ProblemsView.ID, ";
  protected final String TEXT_13 = "IPageLayout.ID_PROP_SHEET, FormView.ID);" + NL + "\t}" + NL;
  protected final String TEXT_14 = NL + "\t/**" + NL + "\t * The History view too, for models on a CDO server." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\t@Override" + NL + "\tprotected List<String> getShowViewIds()" + NL + "\t{" + NL + "\t\tList<String> ids = new ArrayList<>(super.getShowViewIds());" + NL + "\t\tids.add(HistoryView.ID);" + NL + "\t\treturn ids;" + NL + "\t}" + NL;
  protected final String TEXT_15 = NL + "}";
  protected final String TEXT_16 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenModel genModel = (GenModel)argument;
    String className = ApplicationNames.perspectiveClassName(genModel);
    boolean problems = ApplicationNames.validation(genModel) != ApplicationNames.Validation.NONE;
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
    genModel.addImport("com.humanfactor.emf.vernacular.app.ui.ModelPerspective");
    genModel.addImport("java.util.List");
    genModel.addImport("org.eclipse.ui.IPageLayout");
    genModel.addImport("com.humanfactor.emf.vernacular.app.ui.FormView");
    if (ApplicationNames.cdo(genModel)) {
    genModel.addImport("java.util.ArrayList");
    genModel.addImport("com.humanfactor.emf.vernacular.app.ui.HistoryView");
    }
    if (problems) {
    genModel.addImport("com.humanfactor.emf.vernacular.validation.ui.ProblemsView");
    }
    stringBuffer.append(TEXT_5);
    stringBuffer.append(ApplicationNames.applicationName(genModel));
    stringBuffer.append(TEXT_6);
    if (problems) {
    stringBuffer.append(TEXT_7);
    }
    stringBuffer.append(TEXT_8);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_9);
    stringBuffer.append(ApplicationNames.perspectiveId(genModel));
    stringBuffer.append(TEXT_10);
    stringBuffer.append(ApplicationNames.navigatorClassName(genModel));
    stringBuffer.append(TEXT_11);
    if (problems) {
    stringBuffer.append(TEXT_12);
    }
    stringBuffer.append(TEXT_13);
    if (ApplicationNames.cdo(genModel)) {
    stringBuffer.append(TEXT_14);
    }
    stringBuffer.append(TEXT_15);
    genModel.emitSortedImports();
    stringBuffer.append(TEXT_16);
    return stringBuffer.toString();
  }
}
