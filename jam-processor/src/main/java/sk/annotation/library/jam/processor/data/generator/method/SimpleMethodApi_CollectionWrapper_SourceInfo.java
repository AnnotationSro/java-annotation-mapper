package sk.annotation.library.jam.processor.data.generator.method;

import sk.annotation.library.jam.processor.data.MapperClassInfo;
import sk.annotation.library.jam.processor.data.MethodCallApi;
import sk.annotation.library.jam.processor.data.TypeWithVariableInfo;
import sk.annotation.library.jam.processor.data.confwrappers.FieldMappingData;
import sk.annotation.library.jam.processor.data.confwrappers.FieldValueAccessData;
import sk.annotation.library.jam.processor.data.keys.MethodConfigKey;
import sk.annotation.library.jam.processor.data.mapi.MethodApiFullSyntax;
import sk.annotation.library.jam.processor.sourcewriter.SourceGeneratorContext;
import sk.annotation.library.jam.processor.utils.ElementUtils;
import sk.annotation.library.jam.processor.utils.TypeUtils;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Maps a list wrapper - a class whose only property is a collection / array, e.g. JAXB {@code Items { List<Item> item; }} -
 * to a collection / array and back.
 */
public class SimpleMethodApi_CollectionWrapper_SourceInfo extends AbstractMethodSourceInfo {
	private final FieldValueAccessData wrappedField;
	private final boolean unwrap;

	private MethodCallApi methodCallApi = null;
	private boolean analyzeRequired = true;

	private SimpleMethodApi_CollectionWrapper_SourceInfo(MapperClassInfo ownerClassInfo, MethodApiFullSyntax methodApiParams, FieldValueAccessData wrappedField, boolean unwrap) {
		super(ownerClassInfo, methodApiParams);
		this.wrappedField = wrappedField;
		this.unwrap = unwrap;
	}

	static AbstractMethodSourceInfo tryCreate(ProcessingEnvironment processingEnv, MapperClassInfo ownerClassInfo, MethodApiFullSyntax methodApiParams, TypeMirror srcType, TypeMirror dstType) {
		boolean srcIsCollection = TypeUtils.isArrayOrCollection(processingEnv, srcType);
		boolean dstIsCollection = TypeUtils.isArrayOrCollection(processingEnv, dstType);
		if (srcIsCollection == dstIsCollection) return null;

		FieldValueAccessData wrappedField = findWrappedCollection(processingEnv, dstIsCollection ? srcType : dstType, dstIsCollection);
		if (wrappedField == null) return null;
		return new SimpleMethodApi_CollectionWrapper_SourceInfo(ownerClassInfo, methodApiParams, wrappedField, dstIsCollection);
	}

	private static FieldValueAccessData findWrappedCollection(ProcessingEnvironment processingEnv, TypeMirror type, boolean forReading) {
		if (!(type instanceof DeclaredType)) return null;
		Element element = ((DeclaredType) type).asElement();
		if (element.getKind() != ElementKind.CLASS) return null;
		String packageName = processingEnv.getElementUtils().getPackageOf(element).getQualifiedName().toString();
		if (packageName.startsWith("java.") || packageName.startsWith("javax.")) return null;

		// Any other property would be lost by the mapping
		Map<String, FieldValueAccessData> fields = ElementUtils.findAllAccesableFields(processingEnv, type);
		if (fields.size() != 1) return null;

		FieldValueAccessData field = fields.values().iterator().next();
		if (forReading ? !field.isReadable() : !field.isWritableOrFilledViaGetter()) return null;
		TypeMirror fieldType = forReading ? field.getTypeOfGetter() : field.getTypeOfSetter();
		if (fieldType == null || !TypeUtils.isArrayOrCollection(processingEnv, fieldType)) return null;
		return field;
	}

	@Override
	protected void analyzeAndGenerateDependMethods(ProcessingEnvironment processingEnv, MethodConfigKey forMethodConfig) {
		if (analyzeRequired) {
			analyzeRequired = false;
			sourcesForImports.add(wrappedField);

			if (unwrap) {
				TypeMirror dstType = methodApiFullSyntax.getReturnType().getType(processingEnv);
				methodCallApi = findOrCreateOwnMethod(processingEnv, forMethodConfig, null, wrappedField.getTypeOfGetter(), dstType);
			}
			else {
				TypeMirror srcType = methodApiFullSyntax.getRequiredParams().get(0).getVariableType().getType(processingEnv);
				methodCallApi = findOrCreateOwnMethod(processingEnv, forMethodConfig, null, srcType, wrappedField.getTypeOfSetter());
			}
		}

		if (methodCallApi.getOutGeneratedMethod() != null) {
			methodCallApi.getOutGeneratedMethod().analyzeAndGenerateDependMethods(processingEnv, forMethodConfig, this);
		}
	}

	@Override
	protected void writeSourceCodeBody(SourceGeneratorContext ctx) {
		TypeWithVariableInfo varSrc = methodApiFullSyntax.getRequiredParams().get(0);
		String retName = varRet.getVariableName();
		boolean returnParam = methodApiFullSyntax.isGenerateReturnParamRequired();

		if (unwrap) {
			ctx.pw.print("\n");
			if (returnParam) ctx.pw.print(retName);
			else varRet.writeSourceCode(ctx, true, false);
			ctx.pw.print(" = ");

			List<String> params = new ArrayList<>(2);
			params.add(wrappedField.getSourceForGetter(varSrc.getVariableName()));
			if (returnParam) params.add(retName);
			methodCallApi.genSourceForCallWithStringParam(ctx, params, methodApiFullSyntax.getParams(), this);
			ctx.pw.print(";");
			return;
		}

		writeSourceInstanceCacheLoad(ctx, varSrc, varRet);
		if (returnParam) {
			ctx.pw.print("\nif (" + retName + " == null) {\n\t" + retName);
		}
		else {
			ctx.pw.print("\n");
			varRet.writeSourceCode(ctx, true, false);
		}
		ctx.pw.print(" = ");
		writeConstructor(ctx, varRet);
		ctx.pw.print(";");
		if (returnParam) ctx.pw.print("\n}");
		writeSourceInstanceCacheRegister(ctx, varSrc, varRet);

		ctx.pw.print("\n");
		FieldMappingData.writeValueToDestination(ctx, this, wrappedField, retName, false, currentValue -> {
			List<String> params = new ArrayList<>(2);
			params.add(varSrc.getVariableName());
			params.add(currentValue);
			methodCallApi.genSourceForCallWithStringParam(ctx, params, methodApiFullSyntax.getParams(), this);
		});
	}
}
