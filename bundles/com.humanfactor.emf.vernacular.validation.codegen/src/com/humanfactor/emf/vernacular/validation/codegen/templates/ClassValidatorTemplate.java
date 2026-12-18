package com.humanfactor.emf.vernacular.validation.codegen.templates;

import java.util.List;
import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.validation.codegen.*;

public class ClassValidatorTemplate
{
  protected static String nl;
  public static synchronized ClassValidatorTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    ClassValidatorTemplate result = new ClassValidatorTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "/**" + NL + " * ";
  protected final String TEXT_2 = NL + " */";
  protected final String TEXT_3 = NL + "package ";
  protected final String TEXT_4 = ";" + NL;
  protected final String TEXT_5 = NL + NL + "/**" + NL + " * <!-- begin-user-doc -->" + NL + " * The validation rules for ";
  protected final String TEXT_6 = " objects." + NL + " * Rules for the classes it extends apply as well." + NL + " * <!-- end-user-doc -->" + NL + " * @generated" + NL + " */" + NL + "public class ";
  protected final String TEXT_7 = " extends ClassValidator<";
  protected final String TEXT_8 = ">" + NL + "{" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic ";
  protected final String TEXT_9 = "()" + NL + "\t{" + NL + "\t\tsuper(";
  protected final String TEXT_10 = ");" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * Add rules here, then change {@code @generated} to {@code @generated NOT} so" + NL + "\t * regeneration keeps them." + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\t@Override" + NL + "\tprotected void createRules(List<Rule<? super ";
  protected final String TEXT_11 = ">> rules)" + NL + "\t{";
  protected final String TEXT_12 = NL + "\t\trules.add(";
  protected final String TEXT_13 = "());";
  protected final String TEXT_14 = NL + "\t}";
  protected final String TEXT_15 = NL + NL + "\t/**" + NL + "\t * ";
  protected final String TEXT_16 = NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tprotected Rule<";
  protected final String TEXT_17 = "> ";
  protected final String TEXT_18 = "()" + NL + "\t{" + NL + "\t\treturn ";
  protected final String TEXT_19 = ";" + NL + "\t}";
  protected final String TEXT_20 = NL + NL + "}";
  protected final String TEXT_21 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenClass genClass = (GenClass)argument; GenPackage genPackage = genClass.getGenPackage(); GenModel genModel = genPackage.getGenModel();
    String className = ValidationNames.validatorClassName(genClass);
    List<RuleSpec> rules = ValidationAnnotations.rules(genClass);
    {GenBase copyrightHolder = argument instanceof GenBase ? (GenBase)argument : null;
    if (copyrightHolder != null && copyrightHolder.hasCopyright()) {
    stringBuffer.append(TEXT_1);
    stringBuffer.append(copyrightHolder.getCopyright(copyrightHolder.getGenModel().getIndentation(stringBuffer)));
    stringBuffer.append(TEXT_2);
    }}
    stringBuffer.append(TEXT_3);
    stringBuffer.append(ValidationNames.packageName(genPackage));
    stringBuffer.append(TEXT_4);
    genModel.markImportLocation(stringBuffer);
    genModel.addImport("java.util.List");
    genModel.addImport("com.humanfactor.emf.vernacular.validation.ClassValidator");
    genModel.addImport("com.humanfactor.emf.vernacular.validation.Rule");
    String type = genClass.getImportedInterfaceName() + genClass.getInterfaceWildTypeArguments();
    stringBuffer.append(TEXT_5);
    stringBuffer.append(genClass.getFormattedName());
    stringBuffer.append(TEXT_6);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_7);
    stringBuffer.append(type);
    stringBuffer.append(TEXT_8);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_9);
    stringBuffer.append(genClass.getQualifiedClassifierAccessor());
    stringBuffer.append(TEXT_10);
    stringBuffer.append(type);
    stringBuffer.append(TEXT_11);
    for (RuleSpec rule : rules) {
    stringBuffer.append(TEXT_12);
    stringBuffer.append(rule.getMethodName());
    stringBuffer.append(TEXT_13);
    }
    stringBuffer.append(TEXT_14);
    for (RuleSpec rule : rules) {
    stringBuffer.append(TEXT_15);
    stringBuffer.append(rule.getDescription());
    stringBuffer.append(TEXT_16);
    stringBuffer.append(type);
    stringBuffer.append(TEXT_17);
    stringBuffer.append(rule.getMethodName());
    stringBuffer.append(TEXT_18);
    stringBuffer.append(rule.getExpression(genModel));
    stringBuffer.append(TEXT_19);
    }
    stringBuffer.append(TEXT_20);
    genModel.emitSortedImports();
    stringBuffer.append(TEXT_21);
    return stringBuffer.toString();
  }
}
