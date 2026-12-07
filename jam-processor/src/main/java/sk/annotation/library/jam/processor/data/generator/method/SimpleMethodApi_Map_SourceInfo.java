package sk.annotation.library.jam.processor.data.generator.method;

import sk.annotation.library.jam.processor.data.MapperClassInfo;
import sk.annotation.library.jam.processor.data.MethodCallApi;
import sk.annotation.library.jam.processor.data.TypeInfo;
import sk.annotation.library.jam.processor.data.TypeWithVariableInfo;
import sk.annotation.library.jam.processor.data.constructors.TypeConstructorInfo;
import sk.annotation.library.jam.processor.data.generator.row.AbstractRowValueTransformator;
import sk.annotation.library.jam.processor.data.keys.MethodConfigKey;
import sk.annotation.library.jam.processor.data.mapi.MethodApiFullSyntax;
import sk.annotation.library.jam.processor.sourcewriter.ImportsTypeDefinitions;
import sk.annotation.library.jam.processor.sourcewriter.SourceGeneratorContext;
import sk.annotation.library.jam.processor.utils.NameUtils;
import sk.annotation.library.jam.processor.utils.TypeUtils;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import java.util.ArrayList;
import java.util.List;

public class SimpleMethodApi_Map_SourceInfo extends AbstractMethodSourceInfo {
    public SimpleMethodApi_Map_SourceInfo(MapperClassInfo ownerClassInfo, MethodApiFullSyntax methodApiParams) {
        super(ownerClassInfo, methodApiParams);
    }


    private MethodCallApi methodCallApiKeys = null;
    private MethodCallApi methodCallApiValues = null;

	private AbstractRowValueTransformator rowFieldGeneratorForKeys = null;
	private AbstractRowValueTransformator rowFieldGeneratorForValues = null;

    private TypeConstructorInfo mapConstructorType = null;
    private boolean analyzeRequired = true;
	private List<TypeMirror> dstTypeList = null;
    private List<TypeMirror> srcTypeList = null;

    @Override
    protected void analyzeAndGenerateDependMethods(ProcessingEnvironment processingEnv, MethodConfigKey forMethodConfig) {
        if (analyzeRequired) {
            analyzeRequired = false;

            mapConstructorType = new TypeConstructorInfo(methodApiFullSyntax.getReturnType(), false);

            // Find source and destination types
            dstTypeList = TypeUtils.getParametrizedTypes(this.methodApiFullSyntax.getReturnType().getType(processingEnv));
            srcTypeList = TypeUtils.getParametrizedTypes(this.methodApiFullSyntax.getRequiredParams().get(0).getVariableType().getType(processingEnv));
            if (dstTypeList != null && srcTypeList != null && dstTypeList.size() == 2 && srcTypeList.size() == 2) {
                /* Maybe it will be needed to find out context of this method */
                methodCallApiKeys = findOrCreateOwnMethod(processingEnv, forMethodConfig, null, srcTypeList.get(0), dstTypeList.get(0));
                methodCallApiValues = findOrCreateOwnMethod(processingEnv, forMethodConfig, null, srcTypeList.get(1), dstTypeList.get(1));
            }
        }

        // call reference for type ...
        if (methodCallApiKeys != null && methodCallApiKeys.getOutGeneratedMethod() != null) {
            methodCallApiKeys.getOutGeneratedMethod().analyzeAndGenerateDependMethods(processingEnv, forMethodConfig, this);
        }
        if (methodCallApiValues != null && methodCallApiValues.getOutGeneratedMethod() != null) {
            methodCallApiValues.getOutGeneratedMethod().analyzeAndGenerateDependMethods(processingEnv, forMethodConfig, this);
        }
    }

    @Override
    public void registerImports(ProcessingEnvironment processingEnv, ImportsTypeDefinitions imports) {
        super.registerImports(processingEnv, imports);
        if (mapConstructorType != null) mapConstructorType.registerImports(processingEnv, imports);
    }

    @Override
    protected void writeSourceCodeBody(SourceGeneratorContext ctx) {

        // return
        TypeWithVariableInfo varSrc = this.methodApiFullSyntax.getRequiredParams().get(0);
        String srcVarName = varSrc.getVariableName();
        String dstVarName = this.varRet.getVariableName();

        writeSourceInstanceCacheLoad(ctx, varSrc, varRet);

        if (this.methodApiFullSyntax.isGenerateReturnParamRequired()) {
            ctx.pw.print("\nif (");
            ctx.pw.print(dstVarName);
            ctx.pw.print(" == null) {");
            ctx.pw.print("\n\t");
            ctx.pw.print(dstVarName);
        }
        else {
            // Declare variable ...
            ctx.pw.print("\n");
            varRet.writeSourceCode(ctx, true, false);
            ctx.pw.print(" ");
        }
        ctx.pw.print(" = ");
        mapConstructorType.writeSourceCodeWithParams(ctx);
        ctx.pw.print(";");
        if (this.methodApiFullSyntax.isGenerateReturnParamRequired()) {
            ctx.pw.print("\n}");
            writeClearOrReplace(ctx, dstVarName, () -> mapConstructorType.writeSourceCodeWithParams(ctx));
        }

        writeSourceInstanceCacheRegister(ctx, varSrc, varRet);

        ctx.pw.print("\n\n// Copy values");
        String tmpLocalProperty = NameUtils.findBestNameAndUpdateSet(this.usedNames, "entry");

        List<TypeMirror> inArgs = TypeUtils.isDeclaredKind(varSrc.getVariableType().getType(ctx.processingEnv))
                ? new ArrayList<>(((DeclaredType) varSrc.getVariableType().getType(ctx.processingEnv)).getTypeArguments()) : null;
        ctx.pw.print("\nfor (Map.Entry<");
        writeEntryType(ctx, inArgs, 0);
        ctx.pw.print(",");
        writeEntryType(ctx, inArgs, 1);
        ctx.pw.print("> ");
        ctx.pw.print(tmpLocalProperty);
        ctx.pw.print(" : ");
        ctx.pw.print(srcVarName);
        ctx.pw.print(".entrySet()) {");
        ctx.pw.print("\n\t");
        ctx.pw.print(dstVarName);
        ctx.pw.print(".put(");

        if (rowFieldGeneratorForKeys!=null) {
			ctx.pw.print(rowFieldGeneratorForKeys.generateRowTransform(ctx, srcTypeList.get(0), dstTypeList.get(0), tmpLocalProperty + ".getKey()"));
		}
        else if (methodCallApiKeys == null) {
            ctx.pw.print(tmpLocalProperty + ".getKey()");
        } else {
            List<String> params = new ArrayList<>(2);
            params.add(tmpLocalProperty + ".getKey()");
            params.add("null");
            methodCallApiKeys.genSourceForCallWithStringParam(ctx, params, methodApiFullSyntax.getParams(), this);
        }

        ctx.pw.print(", ");

		if (rowFieldGeneratorForValues!=null) {
			ctx.pw.print(rowFieldGeneratorForValues.generateRowTransform(ctx, srcTypeList.get(1), dstTypeList.get(1), tmpLocalProperty + ".getValue()"));
		}
		else if (methodCallApiValues == null) {
            ctx.pw.print(tmpLocalProperty + ".getValue()");
        } else {
            List<String> params = new ArrayList<>(2);
            params.add(tmpLocalProperty + ".getValue()");
            params.add("null");
            methodCallApiValues.genSourceForCallWithStringParam(ctx, params, methodApiFullSyntax.getParams(), this);
        }
        ctx.pw.print(");");


        ctx.pw.print("\n}");

        ctx.pw.print(";");
    }


    // Input widened to Map<K, ? extends V> (shared with a Kotlin caller) needs a matching entry type
    private void writeEntryType(SourceGeneratorContext ctx, List<TypeMirror> inArgs, int index) {
        if (inArgs != null && inArgs.size() == 2 && TypeUtils.isWildcardKind(inArgs.get(index))) ctx.pw.print("? extends ");
        new TypeInfo(srcTypeList.get(index)).writeSourceCode(ctx);
    }
}
