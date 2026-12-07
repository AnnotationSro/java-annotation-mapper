package sk.annotation.library.jam.processor.data.generator.row;

import sk.annotation.library.jam.processor.data.MapperClassInfo;
import sk.annotation.library.jam.processor.data.generator.row.datetime.DateTimeType;
import sk.annotation.library.jam.processor.data.generator.row.datetime.DateTimeTypes;
import sk.annotation.library.jam.processor.sourcewriter.JavaClassWriter;
import sk.annotation.library.jam.processor.sourcewriter.SourceGeneratorContext;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.type.TypeMirror;

/**
 * Conversions between date-time types and their ISO text, composed from {@link DateTimeType} generators;
 * the generated mapper needs no runtime support.
 * Date to Date subtype conversions stay in {@link DateRowValueTransformator}.
 */
public class DateTimeRowValueTransformator extends AbstractRowValueTransformator {
	public static final DateTimeRowValueTransformator instance = new DateTimeRowValueTransformator();

	@Override
	boolean accept(ProcessingEnvironment processingEnv, MapperClassInfo ownerClassInfo, TypeMirror source, TypeMirror destination) {
		DateTimeType src = DateTimeTypes.find(processingEnv, source, true);
		DateTimeType dst = DateTimeTypes.find(processingEnv, destination, false);
		if (src == null || dst == null) return false;
		if (src.isUtilDate() && dst.isUtilDate()) return false;
		return !isCopy(src, dst) || src.isMutable();
	}

	@Override
	public String generateRowTransform(SourceGeneratorContext ctx, TypeMirror source, TypeMirror destination, String varValue) {
		DateTimeType src = DateTimeTypes.find(ctx.processingEnv, source, true);
		DateTimeType dst = DateTimeTypes.find(ctx.processingEnv, destination, false);

		if (isCopy(src, dst)) {
			return varValue + "==null ? null : (" + ctx.javaClassWriter.imports.resolveType(destination) + ") " + varValue + ".clone()";
		}
		JavaClassWriter writer = ctx.javaClassWriter;
		if (dst == DateTimeTypes.STRING) return src.generateToText(writer, varValue);
		if (dst == DateTimeTypes.XML_GREGORIAN_CALENDAR) return src.generateToXml(writer, varValue);
		return dst.generateFromZoned(writer, src.generateToZoned(writer, varValue));
	}

	private static boolean isCopy(DateTimeType src, DateTimeType dst) {
		return src == dst || src == DateTimeTypes.GREGORIAN_CALENDAR && dst == DateTimeTypes.CALENDAR;
	}
}
