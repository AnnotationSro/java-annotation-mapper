package sk.annotation.library.jam.processor.data.generator.row.datetime;

import sk.annotation.library.jam.processor.utils.TypeUtils;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import java.util.*;

import static sk.annotation.library.jam.processor.data.generator.row.datetime.DateTimeMembers.*;

/**
 * Supported date-time types and the code generated for their conversions.
 */
public final class DateTimeTypes {

	public static final DateTimeType STRING = new DateTimeType("java.lang.String")
			.toZoned(toZonedBody("String", TEMPORAL + " temporal = dateTime_parse(value);"
					+ "\nif (temporal == null) return null;"
					+ "\nif (temporal instanceof java.time.ZonedDateTime) return ((java.time.ZonedDateTime) temporal).withZoneSameInstant(" + ZONE + ");"
					+ "\nif (temporal instanceof java.time.LocalDateTime) return ((java.time.LocalDateTime) temporal).atZone(" + ZONE + ");"
					+ "\nif (temporal instanceof java.time.LocalDate) return ((java.time.LocalDate) temporal).atStartOfDay(" + ZONE + ");"
					+ "\nif (temporal instanceof java.time.OffsetTime) return ((java.time.OffsetTime) temporal).atDate(java.time.LocalDate.now(" + ZONE + ")).atZoneSameInstant(" + ZONE + ");"
					+ "\nif (temporal instanceof java.time.LocalTime) return ((java.time.LocalTime) temporal).atDate(java.time.LocalDate.now(" + ZONE + ")).atZone(" + ZONE + ");"
					+ "\nif (temporal instanceof java.time.YearMonth) return ((java.time.YearMonth) temporal).atDay(1).atStartOfDay(" + ZONE + ");"
					+ "\nreturn ((java.time.Year) temporal).atDay(1).atStartOfDay(" + ZONE + ");", PARSE))
			.toXml(toXmlBody("String", TEMPORAL + " temporal = dateTime_parse(value);"
					+ "\nif (temporal == null) return null;"
					+ "\nif (temporal instanceof java.time.ZonedDateTime) return dateTime_xmlLexical(" + format("ISO_OFFSET_DATE_TIME", "temporal") + ");"
					+ "\nif (temporal instanceof java.time.LocalDateTime) return dateTime_xmlLexical(" + format("ISO_LOCAL_DATE_TIME", "temporal") + ");"
					+ "\nif (temporal instanceof java.time.OffsetTime) return dateTime_xmlLexical(" + format("ISO_OFFSET_TIME", "temporal") + ");"
					+ "\nif (temporal instanceof java.time.LocalTime) return dateTime_xmlLexical(" + format("ISO_LOCAL_TIME", "temporal") + ");"
					+ "\nreturn dateTime_xmlLexical(temporal.toString());", PARSE, XML_LEXICAL));

	// getTime(): toInstant() of java.sql.Date / java.sql.Time throws
	public static final DateTimeType UTIL_DATE = xmlViaZoned(new DateTimeType("java.util.Date").utilDate().subtypesAsSource()
			.toZoned(toZoned("java.util.Date", "java.time.Instant.ofEpochMilli(value.getTime()).atZone(" + ZONE + ")"))
			.fromZoned(fromZoned("java.util.Date", "dateTime_toDate", "java.util.Date.from(value.toInstant())"))
			.toText(toText("java.util.Date", "java.time.Instant.ofEpochMilli(value.getTime()).atZone(" + ZONE + ").toOffsetDateTime().toString()")));
	// toInstant() keeps nanoseconds
	public static final DateTimeType SQL_TIMESTAMP = new DateTimeType("java.sql.Timestamp").utilDate()
			.toZoned(toZoned("java.sql.Timestamp", "value.toInstant().atZone(" + ZONE + ")"))
			.fromZoned(fromZoned("java.sql.Timestamp", "dateTime_toTimestamp", "java.sql.Timestamp.from(value.toInstant())"))
			.toText(toText("java.sql.Timestamp", "value.toInstant().atZone(" + ZONE + ").toOffsetDateTime().toString()"))
			.toXml(toXml("java.sql.Timestamp", "dateTime_toXml(value.toInstant().atZone(" + ZONE + "))", XML_FROM_ZONED));
	public static final DateTimeType SQL_DATE = new DateTimeType("java.sql.Date").utilDate()
			.toZoned(toZoned("java.sql.Date", "value.toLocalDate().atStartOfDay(" + ZONE + ")"))
			.fromZoned(fromZoned("java.sql.Date", "dateTime_toSqlDate", "java.sql.Date.valueOf(value.toLocalDate())"))
			.toText(toText("java.sql.Date", "value.toLocalDate().toString()"))
			.toXml(toXmlLexical("java.sql.Date", "value.toLocalDate().toString()"));
	public static final DateTimeType SQL_TIME = new DateTimeType("java.sql.Time").utilDate()
			.toZoned(toZoned("java.sql.Time", "value.toLocalTime().atDate(java.time.LocalDate.now(" + ZONE + ")).atZone(" + ZONE + ")"))
			.fromZoned(fromZoned("java.sql.Time", "dateTime_toSqlTime", "java.sql.Time.valueOf(value.toLocalTime())"))
			.toText(toText("java.sql.Time", "value.toLocalTime().toString()"))
			.toXml(toXmlLexical("java.sql.Time", format("ISO_LOCAL_TIME", "value.toLocalTime()")));

	public static final DateTimeType CALENDAR = calendar(new DateTimeType("java.util.Calendar").mutable().subtypesAsSource());
	public static final DateTimeType GREGORIAN_CALENDAR = calendar(new DateTimeType("java.util.GregorianCalendar").mutable());
	public static final DateTimeType XML_GREGORIAN_CALENDAR = new DateTimeType(XML).mutable().subtypesAsSource()
			.toZoned(toZoned(XML, "value.toGregorianCalendar().toZonedDateTime().withZoneSameInstant(" + ZONE + ")"))
			.fromZoned(XML_FROM_ZONED)
			.toText(toText(XML, "value.toXMLFormat()"));

	public static final DateTimeType INSTANT = new DateTimeType("java.time.Instant")
			.toZoned(toZoned("java.time.Instant", "value.atZone(" + ZONE + ")"))
			.fromZoned(fromZoned("java.time.Instant", "dateTime_toInstant", "value.toInstant()"))
			.toText(TEMPORAL_TO_TEXT)
			.toXml(toXml("java.time.Instant", "dateTime_toXml(value.atZone(" + ZONE + "))", XML_FROM_ZONED));
	public static final DateTimeType ZONED_DATE_TIME = new DateTimeType(ZONED)
			.toZoned(toZoned(ZONED, "value.withZoneSameInstant(" + ZONE + ")"))
			.toText(TEMPORAL_TO_TEXT)
			.toXml(XML_FROM_ZONED);
	public static final DateTimeType OFFSET_DATE_TIME = new DateTimeType("java.time.OffsetDateTime")
			.toZoned(toZoned("java.time.OffsetDateTime", "value.atZoneSameInstant(" + ZONE + ")"))
			.fromZoned(fromZoned("java.time.OffsetDateTime", "dateTime_toOffsetDateTime", "value.toOffsetDateTime()"))
			.toText(TEMPORAL_TO_TEXT)
			.toXml(toXmlLexical("java.time.OffsetDateTime", format("ISO_OFFSET_DATE_TIME", "value")));
	public static final DateTimeType LOCAL_DATE_TIME = new DateTimeType("java.time.LocalDateTime")
			.toZoned(toZoned("java.time.LocalDateTime", "value.atZone(" + ZONE + ")"))
			.fromZoned(fromZoned("java.time.LocalDateTime", "dateTime_toLocalDateTime", "value.toLocalDateTime()"))
			.toText(TEMPORAL_TO_TEXT)
			.toXml(toXmlLexical("java.time.LocalDateTime", format("ISO_LOCAL_DATE_TIME", "value")));
	public static final DateTimeType LOCAL_DATE = new DateTimeType("java.time.LocalDate")
			.toZoned(toZoned("java.time.LocalDate", "value.atStartOfDay(" + ZONE + ")"))
			.fromZoned(fromZoned("java.time.LocalDate", "dateTime_toLocalDate", "value.toLocalDate()"))
			.toText(TEMPORAL_TO_TEXT)
			.toXml(toXmlLexical("java.time.LocalDate", format("ISO_LOCAL_DATE", "value")));
	public static final DateTimeType LOCAL_TIME = new DateTimeType("java.time.LocalTime")
			.toZoned(toZoned("java.time.LocalTime", "value.atDate(java.time.LocalDate.now(" + ZONE + ")).atZone(" + ZONE + ")"))
			.fromZoned(fromZoned("java.time.LocalTime", "dateTime_toLocalTime", "value.toLocalTime()"))
			.toText(TEMPORAL_TO_TEXT)
			.toXml(toXmlLexical("java.time.LocalTime", format("ISO_LOCAL_TIME", "value")));
	public static final DateTimeType OFFSET_TIME = new DateTimeType("java.time.OffsetTime")
			.toZoned(toZoned("java.time.OffsetTime", "value.atDate(java.time.LocalDate.now(" + ZONE + ")).atZoneSameInstant(" + ZONE + ")"))
			.fromZoned(fromZoned("java.time.OffsetTime", "dateTime_toOffsetTime", "value.toOffsetDateTime().toOffsetTime()"))
			.toText(TEMPORAL_TO_TEXT)
			.toXml(toXmlLexical("java.time.OffsetTime", format("ISO_OFFSET_TIME", "value")));
	public static final DateTimeType YEAR = new DateTimeType("java.time.Year")
			.toZoned(toZoned("java.time.Year", "value.atDay(1).atStartOfDay(" + ZONE + ")"))
			.fromZoned(fromZoned("java.time.Year", "dateTime_toYear", "java.time.Year.from(value)"))
			.toText(TEMPORAL_TO_TEXT)
			.toXml(toXmlLexical("java.time.Year", "value.toString()"));
	public static final DateTimeType YEAR_MONTH = new DateTimeType("java.time.YearMonth")
			.toZoned(toZoned("java.time.YearMonth", "value.atDay(1).atStartOfDay(" + ZONE + ")"))
			.fromZoned(fromZoned("java.time.YearMonth", "dateTime_toYearMonth", "java.time.YearMonth.from(value)"))
			.toText(TEMPORAL_TO_TEXT)
			.toXml(toXmlLexical("java.time.YearMonth", "value.toString()"));

	private static final List<DateTimeType> ALL = Collections.unmodifiableList(Arrays.asList(
			STRING, UTIL_DATE, SQL_TIMESTAMP, SQL_DATE, SQL_TIME, CALENDAR, GREGORIAN_CALENDAR, XML_GREGORIAN_CALENDAR,
			INSTANT, ZONED_DATE_TIME, OFFSET_DATE_TIME, LOCAL_DATE_TIME, LOCAL_DATE, LOCAL_TIME, OFFSET_TIME, YEAR, YEAR_MONTH));

	private static final Map<String, DateTimeType> BY_NAME = new LinkedHashMap<>();
	static {
		for (DateTimeType type : ALL) BY_NAME.put(type.getClassName(), type);
	}

	private DateTimeTypes() {
	}

	// Calendar members take java.util.Calendar, so they serve GregorianCalendar as well
	private static DateTimeType calendar(DateTimeType type) {
		return xmlViaZoned(type
				.toZoned(toZoned("java.util.Calendar", "value.toInstant().atZone(" + ZONE + ")"))
				.fromZoned(fromZoned("java.util.GregorianCalendar", "dateTime_toGregorianCalendar", "java.util.GregorianCalendar.from(value)"))
				.toText(toText("java.util.Calendar", "value.toInstant().atZone(" + ZONE + ").toOffsetDateTime().toString()")));
	}

	// XML is created from the ZonedDateTime form
	private static DateTimeType xmlViaZoned(DateTimeType type) {
		String paramType = "java.util.Date".equals(type.getClassName()) ? "java.util.Date" : "java.util.Calendar";
		return type.toXml(toXml(paramType, "dateTime_toXml(dateTime_toZoned(value))", XML_FROM_ZONED, type.getToZoned()));
	}

	/** @param source subtypes are accepted only as a source (e.g. a {@code Calendar} subclass) */
	public static DateTimeType find(ProcessingEnvironment processingEnv, TypeMirror type, boolean source) {
		if (!TypeUtils.isDeclaredKind(type)) return null;
		String name = ((TypeElement) ((DeclaredType) type).asElement()).getQualifiedName().toString();
		DateTimeType found = BY_NAME.get(name);
		if (found != null || !source) return found;

		for (DateTimeType candidate : ALL) {
			if (candidate.isSubtypesAsSource() && isSubtype(processingEnv, type, candidate.getClassName())) return candidate;
		}
		return null;
	}

	private static boolean isSubtype(ProcessingEnvironment processingEnv, TypeMirror type, String superTypeName) {
		// Null when the module (java.sql, java.xml) is not readable by the compiled code
		TypeElement superType = processingEnv.getElementUtils().getTypeElement(superTypeName);
		if (superType == null) return false;
		return processingEnv.getTypeUtils().isSubtype(processingEnv.getTypeUtils().erasure(type), processingEnv.getTypeUtils().erasure(superType.asType()));
	}
}
