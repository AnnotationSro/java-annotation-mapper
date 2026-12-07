package sk.annotation.library.jam.processor.data.confwrappers;

import sk.annotation.library.jam.annotations.enums.ApplyFieldStrategy;
import sk.annotation.library.jam.annotations.enums.ConfigErrorReporting;
import sk.annotation.library.jam.processor.data.MethodCallApi;
import sk.annotation.library.jam.processor.data.TypeInfo;
import sk.annotation.library.jam.processor.data.TypeWithVariableInfo;
import sk.annotation.library.jam.processor.data.generator.method.AbstractMethodSourceInfo;
import sk.annotation.library.jam.processor.data.generator.method.SimpleMethodApi_CopyField_SourceInfo;
import sk.annotation.library.jam.processor.data.generator.row.AbstractRowValueTransformator;
import sk.annotation.library.jam.processor.data.keys.MethodConfigKey;
import sk.annotation.library.jam.processor.data.mapi.MethodApiFullSyntax;
import sk.annotation.library.jam.processor.sourcewriter.SourceGeneratorContext;
import sk.annotation.library.jam.processor.utils.commons.ExceptionUtils;
import sk.annotation.library.jam.processor.utils.commons.ObjectUtils;
import sk.annotation.library.jam.processor.utils.commons.StringUtils;

import javax.tools.Diagnostic;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class FieldMappingData {
	private FieldValueAccessData src;
	private FieldValueAccessData dst;

	private boolean srcIgnored = false;
	private boolean dstIgnored = false;

	private ApplyFieldStrategy fieldStrategy = ApplyFieldStrategy.ALWAYS;

	// If missing SOURCE or DESTINATION
	private ConfigErrorReporting srcConfigErrorReportingLevel;
	private ConfigErrorReporting dstConfigErrorReportingLevel;

	private String methodNameRequired = null;
	private AbstractRowValueTransformator rowValueTransformator = null;
	private MethodCallApi methodCallApi = null;    // If it is null, transformation is called via this method, otherwise there are used SETTERS/GETTERS directly

	// Same mapping can be written for multiple method variants
	private boolean problemReported = false;

	@Override
	public String toString() {
		return "FieldMappingData{" +
				"src=" + src +
				", dst=" + dst + '}';
	}

	protected String getCodeNoteWithDetectedProblem(boolean writable) {
		FieldValueAccessData field = writable ? dst : this.src;

		List<String> tags = new ArrayList<>(2);

		if (writable && dstIgnored) tags.add("IGNORED");
		else if (!writable && srcIgnored) tags.add("IGNORED");

		if (tags.isEmpty()) {
			if (field == null) {
				tags.add("UNKNOWN");
			} else {
				if (writable && !field.isWritableOrFilledViaGetter()) tags.add("CANNOT WRITE");
				else if (!writable && !field.isReadable()) tags.add("CANNOT READ");
			}
		}


		if (tags.isEmpty()) return "";//tags.add("REQUIRED");

		StringBuilder sb = new StringBuilder();
		// Write tags:
		sb.append(" /*");
		for (int i = 0; i < tags.size(); i++) {
			if (i>0) sb.append(",");
			sb.append(tags.get(i));
		}
		sb.append("*/");

		return sb.toString();
	}
	public void writeSourceCode(SourceGeneratorContext ctx, AbstractMethodSourceInfo ownerMethod, MethodConfigKey methodConfigKey, String varSrcName, String varDstName) {
		try {
			if (writeProblemIfExists(ctx, ownerMethod, methodConfigKey, varSrcName, varDstName)) return;

			// rowValueTransformator
			if (rowValueTransformator != null) {
				ctx.pw.print("\n");
				String[] eee = getDst().getSourceForSetter(varDstName);
				ctx.pw.print(eee[0]);
				ctx.pw.print(eee[1]);

				String varValue = getSrc().getSourceForGetter(varSrcName);
				varValue = rowValueTransformator.generateRowTransform(ctx, src.getTypeOfGetter(), dst.getTypeOfSetter(), varValue);
				ctx.pw.print(varValue);

				ctx.pw.print(eee[2]);
				ctx.pw.print(";");
				return;
			}

			if (getMethodCallApi() != null) {
				writeMethod(ctx, ownerMethod, this, varSrcName, varDstName, ownerMethod.getMethodApiFullSyntax().getParams());
			}

		} catch (Exception ee) {
			ee.printStackTrace();
			ctx.processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING, ExceptionUtils.getStackTrace(ee));
		}
	}

	public boolean isWithoutProblemOrNotIgnored() {
		boolean srcProblem = src==null || !src.isReadable();
		boolean dstProblem = dst==null || !dst.isWritableOrFilledViaGetter();

		if (!srcProblem && !dstProblem && !srcIgnored && !dstIgnored) return true;
		return false;
	}

	protected boolean writeProblemIfExists(SourceGeneratorContext ctx, AbstractMethodSourceInfo ownerMethod, MethodConfigKey methodConfigKey, String varSrcName, String varDstName) {
/*
 SRC=>DST
 dst.fieldName (IGNORED) = src.???
 dst.fieldName (IGNORED) = src.fieldName (IGNORED)


*/
//		if (rowValueTransformator == null) return false;


		boolean srcProblem = src==null || !src.isReadable();
		boolean dstProblem = dst==null || !dst.isWritableOrFilledViaGetter();

		if (isWithoutProblemOrNotIgnored()) return false;

		String rowPrefix;
		String rowPostfix;
		if (srcIgnored && dstIgnored || dstProblem && srcIgnored || srcProblem && dstIgnored) {
			rowPrefix = "//";
			rowPostfix = "\t//INFO:  ignored by configuration";
		}
		else {
			// This is real problem
			rowPrefix = "//";
			rowPostfix = "\t//TODO:  detected problem ";
			ConfigErrorReporting bigestLevel = ConfigErrorReporting.NO_REPORT;
			if (srcProblem && bigestLevel.ordinal()< srcConfigErrorReportingLevel.ordinal()) bigestLevel = srcConfigErrorReportingLevel;
			if (dstProblem && bigestLevel.ordinal()< dstConfigErrorReportingLevel.ordinal()) bigestLevel = dstConfigErrorReportingLevel;
			switch (bigestLevel) {
				case COMPILATION_ERROR:
					rowPrefix = "";
					rowPostfix = "\t//FIXME: detected problem ";
					reportProblem(ctx, ownerMethod, Diagnostic.Kind.ERROR, srcProblem, dstProblem);
					break;
				case WARNINGS_ONLY:
					if (src == null || dst == null) {
						// Nothing to map from/to: only informative
						if (!isMappedByOtherInput(ownerMethod)) reportProblem(ctx, ownerMethod, Diagnostic.Kind.NOTE, srcProblem, dstProblem);
					}
					else reportProblem(ctx, ownerMethod, Diagnostic.Kind.WARNING, srcProblem, dstProblem);
					break;
			}
		}


		ctx.pw.printNewLine();


		StringBuilder sb = new StringBuilder();
		sb.append(rowPrefix);
		String[] eee = ObjectUtils.firstNonNull(dst, src).getSourceForSetter(varDstName);
		sb.append(eee[0]);
		sb.append(getCodeNoteWithDetectedProblem(true));
		sb.append(eee[1]);

		String varValue = ObjectUtils.firstNonNull(src, dst).getSourceForGetter(varSrcName);
		if (rowValueTransformator !=null) varValue = rowValueTransformator.generateRowTransform(ctx, src.getTypeOfGetter(), dst.getTypeOfSetter(), varValue);
		sb.append(varValue);


		sb.append(getCodeNoteWithDetectedProblem(false));
		sb.append(eee[2]);
		sb.append(";");

		int len = 60 - sb.length();
		if (len > 0) {
			sb.append(StringUtils.repeat(" ", len));
		}

		ctx.pw.print(sb.toString());
		ctx.pw.print(rowPostfix);

		return true;
	}

	// Reported on the mapper type: generated transf_* methods have no source element
	private void reportProblem(SourceGeneratorContext ctx, AbstractMethodSourceInfo ownerMethod, Diagnostic.Kind kind, boolean srcProblem, boolean dstProblem) {
		if (problemReported) return;
		problemReported = true;

		List<String> reasons = new ArrayList<>(2);
		if (src == null) reasons.add("missing in source");
		else if (srcProblem) reasons.add("source is not readable");
		if (dst == null) reasons.add("missing in destination");
		else if (dstProblem) reasons.add("destination is not writable");

		String message = "JAM cannot map field "
				+ (src == null ? "?" : "'" + src.getFieldName() + "'")
				+ " -> "
				+ (dst == null ? "?" : "'" + dst.getFieldName() + "'")
				+ " in " + describeMapping(ctx, ownerMethod)
				+ ": " + String.join(", ", reasons);
		ctx.processingEnv.getMessager().printMessage(kind, message, ownerMethod.getOwnerClassInfo().parentElement);
	}

	private boolean isMappedByOtherInput(AbstractMethodSourceInfo ownerMethod) {
		return src == null && ownerMethod instanceof SimpleMethodApi_CopyField_SourceInfo
				&& ((SimpleMethodApi_CopyField_SourceInfo) ownerMethod).isDestinationMappedByOtherInput(this);
	}

	private static String describeMapping(SourceGeneratorContext ctx, AbstractMethodSourceInfo ownerMethod) {
		MethodApiFullSyntax api = ownerMethod.getMethodApiFullSyntax();
		String from = api.getRequiredParams().isEmpty() ? "?" : String.valueOf(api.getRequiredParams().get(0).getVariableType().getType(ctx.processingEnv));
		String to = api.getReturnType() == null ? "?" : String.valueOf(api.getReturnType().getType(ctx.processingEnv));
		return from + " -> " + to;
	}

	protected boolean resolveWrapFunction(FieldMappingData mappingData, ApplyFieldStrategy testStrategy) {
		if (testStrategy != this.fieldStrategy) return false;

		if (fieldStrategy == ApplyFieldStrategy.NEWVALUE_IS_NOT_NULL) {
			// cannot happen if the source is a primitive type
			boolean isPrimitiveMapping = mappingData.getMethodCallApi().getSourceType() != null && mappingData.getMethodCallApi().getSourceType().getKind().isPrimitive();
			return !isPrimitiveMapping;
		}
		if (fieldStrategy == ApplyFieldStrategy.OLDVALUE_IS_NULL) {
			// cannot happen if the destination is a primitive type
			boolean isPrimitiveMapping = mappingData.getMethodCallApi().getDestinationType() != null && mappingData.getMethodCallApi().getDestinationType().getKind().isPrimitive();
			return !isPrimitiveMapping;
		}
		return false;
	}

	protected void writeMethod(SourceGeneratorContext ctx, AbstractMethodSourceInfo ownerMethod, FieldMappingData mappingData,
		String varSrcName, String varDestName, List<TypeWithVariableInfo> otherVariables) {

		ctx.pw.print("\n");

		if (resolveWrapFunction(mappingData, ApplyFieldStrategy.NEWVALUE_IS_NOT_NULL)) {
			ctx.pw.print("if (");
			ctx.pw.print(mappingData.getSrc().getSourceForGetter(varSrcName));
			ctx.pw.print("!=null) ");
		}
		boolean onlyIfOldValueIsNull = resolveWrapFunction(mappingData, ApplyFieldStrategy.OLDVALUE_IS_NULL);
		if (onlyIfOldValueIsNull && !mappingData.getDst().isFilledViaGetter()) {
			ctx.pw.print("if (");
			ctx.pw.print(mappingData.getDst().getSourceForGetter(varDestName));
			ctx.pw.print("==null) ");
		}
		writeValueToDestination(ctx, ownerMethod, mappingData.getDst(), varDestName, onlyIfOldValueIsNull, currentValue -> {
			List<String> params = new ArrayList<>(2);
			params.add(mappingData.getSrc().getSourceForGetter(varSrcName));
			params.add(currentValue);
			mappingData.getMethodCallApi().genSourceForCallWithStringParam(ctx, params, otherVariables, ownerMethod);
		});
	}

	// Getter-only collections are filled in place; there "old value is null" means empty. writeValue gets the current dst value.
	public static void writeValueToDestination(SourceGeneratorContext ctx, AbstractMethodSourceInfo ownerMethod, FieldValueAccessData dst,
											   String varDestName, boolean onlyIfOldValueIsNull, Consumer<String> writeValue) {
		if (!dst.isFilledViaGetter()) {
			String[] eee = dst.getSourceForSetter(varDestName);
			ctx.pw.print(eee[0]);
			ctx.pw.print(eee[1]);
			writeValue.accept(dst.getSourceForGetter(varDestName));
			ctx.pw.print(eee[2]);
			ctx.pw.print(";");
			return;
		}

		String target = ownerMethod.reserveVariableName(dst.getFieldName() + "Target");
		String value = ownerMethod.reserveVariableName(dst.getFieldName() + "Value");

		ctx.pw.print("{");
		ctx.pw.levelSpaceUp();
		ctx.pw.print("\n");
		new TypeInfo(dst.getTypeOfGetter()).writeSourceCode(ctx);
		ctx.pw.print(" " + target + " = " + dst.getSourceForGetter(varDestName) + ";");
		ctx.pw.print("\nif (" + target + " != null" + (onlyIfOldValueIsNull ? " && " + target + ".isEmpty()" : "") + ") {");
		ctx.pw.levelSpaceUp();
		ctx.pw.print("\n");
		new TypeInfo(dst.getTypeOfSetter()).writeSourceCode(ctx);
		ctx.pw.print(" " + value + " = ");
		writeValue.accept(target);
		ctx.pw.print(";");
		ctx.pw.print("\nif (" + value + " != " + target + ") {");
		ctx.pw.print("\n\t" + target + ".clear();");
		ctx.pw.print("\n\tif (" + value + " != null) " + target + ".addAll(" + value + ");");
		ctx.pw.print("\n}");
		ctx.pw.levelSpaceDown();
		ctx.pw.print("\n}");
		ctx.pw.levelSpaceDown();
		ctx.pw.print("\n}");
	}

	public FieldValueAccessData getSrc() {
		return src;
	}

	public void setSrc(FieldValueAccessData src) {
		this.src = src;
	}

	public FieldValueAccessData getDst() {
		return dst;
	}

	public void setDst(FieldValueAccessData dst) {
		this.dst = dst;
	}

	public boolean isSrcIgnored() {
		return srcIgnored;
	}

	public void setSrcIgnored(boolean srcIgnored) {
		this.srcIgnored = srcIgnored;
	}

	public boolean isDstIgnored() {
		return dstIgnored;
	}

	public void setDstIgnored(boolean dstIgnored) {
		this.dstIgnored = dstIgnored;
	}

	public ApplyFieldStrategy getFieldStrategy() {
		return fieldStrategy;
	}

	public void setFieldStrategy(ApplyFieldStrategy fieldStrategy) {
		this.fieldStrategy = fieldStrategy;
	}

	public ConfigErrorReporting getSrcConfigErrorReportingLevel() {
		return srcConfigErrorReportingLevel;
	}

	public void setSrcConfigErrorReportingLevel(ConfigErrorReporting srcConfigErrorReportingLevel) {
		this.srcConfigErrorReportingLevel = srcConfigErrorReportingLevel;
	}

	public ConfigErrorReporting getDstConfigErrorReportingLevel() {
		return dstConfigErrorReportingLevel;
	}

	public void setDstConfigErrorReportingLevel(ConfigErrorReporting dstConfigErrorReportingLevel) {
		this.dstConfigErrorReportingLevel = dstConfigErrorReportingLevel;
	}

	public String getMethodNameRequired() {
		return methodNameRequired;
	}

	public void setMethodNameRequired(String methodNameRequired) {
		this.methodNameRequired = methodNameRequired;
	}

	public AbstractRowValueTransformator getRowValueTransformator() {
		return rowValueTransformator;
	}

	public void setRowValueTransformator(AbstractRowValueTransformator rowValueTransformator) {
		this.rowValueTransformator = rowValueTransformator;
	}

	public MethodCallApi getMethodCallApi() {
		return methodCallApi;
	}

	public void setMethodCallApi(MethodCallApi methodCallApi) {
		this.methodCallApi = methodCallApi;
	}
}
