package com.humanfactor.emf.vernacular.app.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.app.codegen.*;

public class CustomizationTemplate
{
  protected static String nl;
  public static synchronized CustomizationTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    CustomizationTemplate result = new CustomizationTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "/**" + NL + " * ";
  protected final String TEXT_2 = NL + " */";
  protected final String TEXT_3 = NL + "package ";
  protected final String TEXT_4 = ";" + NL;
  protected final String TEXT_5 = NL + NL + "/**" + NL + " * <!-- begin-user-doc -->" + NL + " * The ";
  protected final String TEXT_6 = " application's customizations written in code. Presentation" + NL + " * that needs no code goes in the Vernacular model file in {@code model/}; see the README's" + NL + " * \"Where each customization goes\". To keep a change here, mark its method {@code @generated NOT}." + NL + " * <!-- end-user-doc -->" + NL + " * @generated" + NL + " */" + NL + "public final class ";
  protected final String TEXT_7 = NL + "{" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tprivate ";
  protected final String TEXT_8 = "()" + NL + "\t{" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * Model logic: derived values, operations, reactions, initial values, conditional editing," + NL + "\t * value choices and conversions. A generated feature or operation uses it only if its Ecore" + NL + "\t * declares Vernacular's delegate, {@code http://www.humanfactor.com/vernacular/behavior}; the others run" + NL + "\t * their generated code." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static Behavior createBehavior()" + NL + "\t{" + NL + "\t\treturn Behavior.create();" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * Object actions in context menus and commands, and the drop, copy and paste policies, added to" + NL + "\t * those the model file and annotations declare." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static Interaction createInteraction()" + NL + "\t{" + NL + "\t\treturn Interaction.fromAnnotations();" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * How the navigator's New Child and New Sibling fill in new objects: initializers, and wizards" + NL + "\t * or pages replaced in code, added to the pages the model file and annotations declare." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static Initialization createInitialization()" + NL + "\t{" + NL + "\t\treturn Initialization.fromAnnotations();" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * How values are edited and shown as text everywhere in the application, added to the editors the" + NL + "\t * model file and annotations name: {@code feature}, {@code named}, {@code type} and {@code format}." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static ValueEditors createValueEditors()" + NL + "\t{" + NL + "\t\treturn ValueEditors.fromAnnotations();" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * Adds what runs around saving the document, such as save participants, importers and" + NL + "\t * exporters." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static void configure(ModelDocument document)" + NL + "\t{" + NL + "\t\t// Add save participants, importers and exporters here." + NL + "\t}" + NL + "" + NL + "}";
  protected final String TEXT_9 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenModel genModel = (GenModel)argument;
    String className = ApplicationNames.customizationClassName(genModel);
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
    genModel.addImport("com.humanfactor.emf.vernacular.app.ModelDocument");
    genModel.addImport("com.humanfactor.emf.vernacular.edit.Interaction");
    genModel.addImport("com.humanfactor.emf.vernacular.edit.behavior.Behavior");
    genModel.addImport("com.humanfactor.emf.vernacular.edit.init.Initialization");
    genModel.addImport("com.humanfactor.emf.vernacular.edit.value.ValueEditors");
    stringBuffer.append(TEXT_5);
    stringBuffer.append(ApplicationNames.applicationName(genModel));
    stringBuffer.append(TEXT_6);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_7);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_8);
    genModel.emitSortedImports();
    stringBuffer.append(TEXT_9);
    return stringBuffer.toString();
  }
}
