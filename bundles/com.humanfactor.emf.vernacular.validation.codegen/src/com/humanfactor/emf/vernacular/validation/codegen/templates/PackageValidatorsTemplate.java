package com.humanfactor.emf.vernacular.validation.codegen.templates;

import org.eclipse.emf.codegen.ecore.genmodel.*;
import com.humanfactor.emf.vernacular.validation.codegen.*;

public class PackageValidatorsTemplate
{
  protected static String nl;
  public static synchronized PackageValidatorsTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    PackageValidatorsTemplate result = new PackageValidatorsTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "/**" + NL + " * ";
  protected final String TEXT_2 = NL + " */";
  protected final String TEXT_3 = NL + "package ";
  protected final String TEXT_4 = ";" + NL;
  protected final String TEXT_5 = NL + NL + "/**" + NL + " * <!-- begin-user-doc -->" + NL + " * Registers the validators of the ";
  protected final String TEXT_6 = " package." + NL + " * <!-- end-user-doc -->" + NL + " * @generated" + NL + " */" + NL + "public final class ";
  protected final String TEXT_7 = NL + "{" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tprivate ";
  protected final String TEXT_8 = "()" + NL + "\t{" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * Adds this package's validators to a registry." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static ValidatorRegistry register(ValidatorRegistry registry)" + NL + "\t{";
  protected final String TEXT_9 = NL + "\t\tregistry.register(new ";
  protected final String TEXT_10 = "());";
  protected final String TEXT_11 = NL + "\t\treturn registry;" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * Creates a registry holding this package's validators." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static ValidatorRegistry createRegistry()" + NL + "\t{" + NL + "\t\treturn register(new ValidatorRegistry());" + NL + "\t}" + NL + "" + NL + "}";
  protected final String TEXT_12 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenPackage genPackage = (GenPackage)argument; GenModel genModel = genPackage.getGenModel();
    String className = ValidationNames.validatorsClassName(genPackage);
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
    genModel.addImport("com.humanfactor.emf.vernacular.validation.ValidatorRegistry");
    stringBuffer.append(TEXT_5);
    stringBuffer.append(genPackage.getPackageName());
    stringBuffer.append(TEXT_6);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_7);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_8);
    for (GenClass genClass : genPackage.getGenClasses()) {
    if (ValidationNames.hasValidator(genClass)) {
    stringBuffer.append(TEXT_9);
    stringBuffer.append(ValidationNames.validatorClassName(genClass));
    stringBuffer.append(TEXT_10);
    }
    }
    stringBuffer.append(TEXT_11);
    genModel.emitSortedImports();
    stringBuffer.append(TEXT_12);
    return stringBuffer.toString();
  }
}
