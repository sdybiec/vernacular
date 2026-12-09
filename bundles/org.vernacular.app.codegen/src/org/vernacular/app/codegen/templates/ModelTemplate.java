package org.vernacular.app.codegen.templates;

import java.util.*;
import org.eclipse.emf.codegen.ecore.genmodel.*;
import org.vernacular.app.codegen.*;

public class ModelTemplate
{
  protected static String nl;
  public static synchronized ModelTemplate create(String lineSeparator)
  {
    nl = lineSeparator;
    ModelTemplate result = new ModelTemplate();
    nl = null;
    return result;
  }

  public final String NL = nl == null ? (System.getProperties().getProperty("line.separator")) : nl;
  protected final String TEXT_1 = "/**" + NL + " * ";
  protected final String TEXT_2 = NL + " */";
  protected final String TEXT_3 = NL + "package ";
  protected final String TEXT_4 = ";" + NL;
  protected final String TEXT_5 = NL + NL + "/**" + NL + " * <!-- begin-user-doc -->" + NL + " * The ";
  protected final String TEXT_6 = " model and the application's one document, which the" + NL + " * navigator, editors and actions share." + NL + " * <!-- end-user-doc -->" + NL + " * @generated" + NL + " */" + NL + "public final class ";
  protected final String TEXT_7 = NL + "{" + NL + "\t/**" + NL + "\t * The file extension of the application's models." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static final String EXTENSION = \"";
  protected final String TEXT_8 = "\";" + NL + "" + NL + "\t/**" + NL + "\t * The class each document holds one of." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static final EClass ROOT_CLASS = ";
  protected final String TEXT_9 = ";" + NL + "" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tprivate static ModelDocument document;" + NL + "" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tprivate ";
  protected final String TEXT_10 = "()" + NL + "\t{" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * The application's document, shared by the navigator, editors and actions." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static synchronized ModelDocument getDocument()" + NL + "\t{" + NL + "\t\tif (document == null)" + NL + "\t\t{" + NL + "\t\t\tloadPresentation();" + NL + "\t\t\tdocument = new ModelDocument(ROOT_CLASS, new PresentationAdapterFactory(createItemProviders()," + NL + "\t\t\t\t\tPresentation.fromAnnotations()), DeletionRules.fromAnnotations());";
  protected final String TEXT_11 = NL + "\t\t\tdocument.enableValidation(new VernacularValidator(createValidators()));";
  protected final String TEXT_12 = NL + "\t\t\tdocument.setBehavior(createBehavior());" + NL + "\t\t}" + NL + "\t\treturn document;" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * Loads the Vernacular model files in the application's {@code model/} folder onto the model's packages," + NL + "\t * so the presentation they hold is used. A file that isn't there is left out." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static void loadPresentation()" + NL + "\t{";
  protected final String TEXT_13 = NL + "\t\tloadPresentation(";
  protected final String TEXT_14 = ".eINSTANCE, \"";
  protected final String TEXT_15 = "\");";
  protected final String TEXT_16 = NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tprivate static void loadPresentation(EPackage ePackage, String file)" + NL + "\t{" + NL + "\t\tURI uri = URI.createPlatformPluginURI(\"/";
  protected final String TEXT_17 = "/model/\" + file, true);" + NL + "\t\tif (URIConverter.INSTANCE.exists(uri, null))" + NL + "\t\t{" + NL + "\t\t\tVernacularFiles.load(ePackage, uri);" + NL + "\t\t}" + NL + "\t}" + NL + "" + NL + "\t/**" + NL + "\t * The item providers that give the model's labels, icons, children and properties." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static AdapterFactory createItemProviders()" + NL + "\t{" + NL + "\t\tComposedAdapterFactory itemProviders = new ComposedAdapterFactory();" + NL + "\t\titemProviders.addAdapterFactory(new ResourceItemProviderAdapterFactory());";
  protected final String TEXT_18 = NL + "\t\titemProviders.addAdapterFactory(new ";
  protected final String TEXT_19 = "());";
  protected final String TEXT_20 = NL + "\t\titemProviders.addAdapterFactory(new ReflectiveItemProviderAdapterFactory());" + NL + "\t\treturn itemProviders;" + NL + "\t}";
  protected final String TEXT_21 = NL + NL + "\t/**" + NL + "\t * The validators of the model's classes." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static ValidatorRegistry createValidators()" + NL + "\t{";
  protected final String TEXT_22 = NL + "\t\treturn ModelRules.registry(";
  protected final String TEXT_23 = ".eINSTANCE";
  protected final String TEXT_24 = ", ";
  protected final String TEXT_25 = ");";
  protected final String TEXT_26 = NL + "\t\tValidatorRegistry registry = new ValidatorRegistry();";
  protected final String TEXT_27 = NL + "\t\t";
  protected final String TEXT_28 = ".register(registry);";
  protected final String TEXT_29 = NL + "\t\treturn registry;";
  protected final String TEXT_30 = NL + "\t}";
  protected final String TEXT_31 = NL + "" + NL + "\t/**" + NL + "\t * The behavior written in code, such as functions that compute derived features. A generated feature" + NL + "\t * uses it only if its Ecore declares the setting delegate {@code http://www.vernacular.org/behavior};" + NL + "\t * the others are computed by their generated code. Register behavior here and mark this method" + NL + "\t * {@code @generated NOT}." + NL + "\t * <!-- begin-user-doc -->" + NL + "\t * <!-- end-user-doc -->" + NL + "\t * @generated" + NL + "\t */" + NL + "\tpublic static Behavior createBehavior()" + NL + "\t{" + NL + "\t\treturn Behavior.create();" + NL + "\t}" + NL + "" + NL + "}";
  protected final String TEXT_32 = NL;

  public String generate(Object argument)
  {
    final StringBuffer stringBuffer = new StringBuffer();
    GenModel genModel = (GenModel)argument;
    String className = ApplicationNames.modelClassName(genModel);
    GenClass rootClass = ApplicationNames.rootClass(genModel);
    List<GenPackage> packages = ApplicationNames.packages(genModel);
    boolean generatedItemProviders = ApplicationNames.itemProviders(genModel) == ApplicationNames.ItemProviders.GENERATED;
    ApplicationNames.Validation validation = ApplicationNames.validation(genModel);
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
    genModel.addImport("org.eclipse.emf.common.notify.AdapterFactory");
    genModel.addImport("org.eclipse.emf.common.util.URI");
    genModel.addImport("org.eclipse.emf.ecore.EClass");
    genModel.addImport("org.eclipse.emf.ecore.EPackage");
    genModel.addImport("org.eclipse.emf.ecore.resource.URIConverter");
    genModel.addImport("org.eclipse.emf.edit.provider.ComposedAdapterFactory");
    genModel.addImport("org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory");
    genModel.addImport("org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory");
    genModel.addImport("org.vernacular.app.ModelDocument");
    genModel.addImport("org.vernacular.edit.Presentation");
    genModel.addImport("org.vernacular.edit.PresentationAdapterFactory");
    genModel.addImport("org.vernacular.edit.behavior.Behavior");
    genModel.addImport("org.vernacular.edit.delete.DeletionRules");
    genModel.addImport("org.vernacular.edit.file.VernacularFiles");
    if (validation != ApplicationNames.Validation.NONE) {
    genModel.addImport("org.vernacular.validation.ValidatorRegistry");
    genModel.addImport("org.vernacular.validation.VernacularValidator");
    }
    if (validation == ApplicationNames.Validation.ANNOTATIONS) {
    genModel.addImport("org.vernacular.validation.ModelRules");
    }
    stringBuffer.append(TEXT_5);
    stringBuffer.append(ApplicationNames.applicationName(genModel));
    stringBuffer.append(TEXT_6);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_7);
    stringBuffer.append(ApplicationNames.extension(genModel));
    stringBuffer.append(TEXT_8);
    stringBuffer.append(rootClass.getQualifiedClassifierAccessor());
    stringBuffer.append(TEXT_9);
    stringBuffer.append(className);
    stringBuffer.append(TEXT_10);
    if (validation != ApplicationNames.Validation.NONE) {
    stringBuffer.append(TEXT_11);
    }
    stringBuffer.append(TEXT_12);
    for (GenPackage genPackage : packages) {
    stringBuffer.append(TEXT_13);
    stringBuffer.append(genPackage.getImportedPackageInterfaceName());
    stringBuffer.append(TEXT_14);
    stringBuffer.append(ApplicationNames.presentationFile(genPackage));
    stringBuffer.append(TEXT_15);
    }
    stringBuffer.append(TEXT_16);
    stringBuffer.append(ApplicationNames.pluginId(genModel));
    stringBuffer.append(TEXT_17);
    if (generatedItemProviders) {
    for (GenPackage genPackage : packages) {
    stringBuffer.append(TEXT_18);
    stringBuffer.append(genModel.getImportedName(genPackage.getQualifiedItemProviderAdapterFactoryClassName()));
    stringBuffer.append(TEXT_19);
    }
    }
    stringBuffer.append(TEXT_20);
    if (validation != ApplicationNames.Validation.NONE) {
    stringBuffer.append(TEXT_21);
    if (validation == ApplicationNames.Validation.ANNOTATIONS) {
    stringBuffer.append(TEXT_22);
    for (Iterator<GenPackage> i = packages.iterator(); i.hasNext();) { GenPackage genPackage = i.next();
    stringBuffer.append(genPackage.getImportedPackageInterfaceName());
    stringBuffer.append(TEXT_23);
    if (i.hasNext()) {
    stringBuffer.append(TEXT_24);
    }}
    stringBuffer.append(TEXT_25);
    } else {
    stringBuffer.append(TEXT_26);
    for (GenPackage genPackage : packages) {
    stringBuffer.append(TEXT_27);
    stringBuffer.append(genModel.getImportedName(ApplicationNames.validatorsPackage(genPackage) + "." + ApplicationNames.validatorsClassName(genPackage)));
    stringBuffer.append(TEXT_28);
    }
    stringBuffer.append(TEXT_29);
    }
    stringBuffer.append(TEXT_30);
    }
    stringBuffer.append(TEXT_31);
    genModel.emitSortedImports();
    stringBuffer.append(TEXT_32);
    return stringBuffer.toString();
  }
}
