package sk.annotation.library.jam.processor.data.generator.row.datetime;

import sk.annotation.library.jam.processor.sourcewriter.GeneratedMember;

/**
 * Source of the date-time helper members generated into a mapper.
 * Values with a zone are moved into the system default zone by their instant, values without one are anchored
 * in it; a time without date is read on today's date, a year / year-month at the start of the period.
 */
final class DateTimeMembers {
	static final String ZONE = "java.time.ZoneId.systemDefault()";
	static final String ZONED = "java.time.ZonedDateTime";
	static final String XML = "javax.xml.datatype.XMLGregorianCalendar";
	static final String TEMPORAL = "java.time.temporal.TemporalAccessor";
	private static final String FORMATTER = "java.time.format.DateTimeFormatter";

	static final GeneratedMember PARSE = new GeneratedMember("dateTime_parse(String)", "dateTime_parse",
			"// Offset also without colon (\"+0200\")"
					+ "\nprivate final " + FORMATTER + " dateTime_ISO_DATE_TIME = new java.time.format.DateTimeFormatterBuilder()"
					+ "\n\t\t.append(" + FORMATTER + ".ISO_DATE_TIME).optionalStart().appendOffset(\"+HHMM\", \"Z\").optionalEnd().toFormatter();"
					+ "\nprivate final " + FORMATTER + " dateTime_ISO_TIME = new java.time.format.DateTimeFormatterBuilder()"
					+ "\n\t\t.append(" + FORMATTER + ".ISO_TIME).optionalStart().appendOffset(\"+HHMM\", \"Z\").optionalEnd().toFormatter();"
					+ "\n"
					+ "\n// ISO-8601 text as the type it describes, null for blank text"
					+ "\nprotected " + TEMPORAL + " dateTime_parse(String value) {"
					+ "\n\tif (value == null || value.trim().isEmpty()) return null;"
					+ "\n\tString text = value.trim();"
					+ "\n\tif (text.indexOf('T') >= 0) return dateTime_ISO_DATE_TIME.parseBest(text, java.time.ZonedDateTime::from, java.time.LocalDateTime::from);"
					+ "\n\tif (text.indexOf(':') >= 0) return dateTime_ISO_TIME.parseBest(text, java.time.OffsetTime::from, java.time.LocalTime::from);"
					+ "\n\tint separator = text.indexOf('-', 1);"
					+ "\n\t// Year.parse() would accept any number, e.g. \"42\""
					+ "\n\tif (!(separator < 0 ? text : text.substring(0, separator)).matches(\"\\\\d{4}|[+-]\\\\d{4,10}\")) {"
					+ "\n\t\tthrow new java.time.format.DateTimeParseException(\"Text is not an ISO-8601 date-time\", value, 0);"
					+ "\n\t}"
					+ "\n\tif (separator < 0) return java.time.Year.parse(text);"
					+ "\n\tif (text.indexOf('-', separator + 1) < 0) return java.time.YearMonth.parse(text);"
					+ "\n\treturn java.time.LocalDate.parse(text);"
					+ "\n}");

	static final GeneratedMember DATATYPE_FACTORY = new GeneratedMember("dateTime_datatypeFactory()", "dateTime_datatypeFactory",
			"// DatatypeFactory.newInstance() performs a service lookup on every call"
					+ "\nprivate volatile javax.xml.datatype.DatatypeFactory dateTime_datatypeFactoryInstance;"
					+ "\n"
					+ "\nprotected javax.xml.datatype.DatatypeFactory dateTime_datatypeFactory() {"
					+ "\n\tif (dateTime_datatypeFactoryInstance == null) {"
					+ "\n\t\ttry {"
					+ "\n\t\t\tdateTime_datatypeFactoryInstance = javax.xml.datatype.DatatypeFactory.newInstance();"
					+ "\n\t\t} catch (javax.xml.datatype.DatatypeConfigurationException e) {"
					+ "\n\t\t\tthrow new IllegalStateException(e);"
					+ "\n\t\t}"
					+ "\n\t}"
					+ "\n\treturn dateTime_datatypeFactoryInstance;"
					+ "\n}");

	// Lexical XML Schema form keeps the type: xs:date, xs:time, xs:dateTime without timezone, xs:gYear, ...
	static final GeneratedMember XML_LEXICAL = GeneratedMember.nullSafeMethod(XML, "dateTime_xmlLexical", "String",
			"return dateTime_datatypeFactory().newXMLGregorianCalendar(value);", DATATYPE_FACTORY);

	static final GeneratedMember XML_FROM_ZONED = toXml(ZONED,
			"dateTime_datatypeFactory().newXMLGregorianCalendar(java.util.GregorianCalendar.from(value))", DATATYPE_FACTORY);

	static final GeneratedMember TEMPORAL_TO_TEXT = toText(TEMPORAL, "value.toString()");

	private DateTimeMembers() {
	}

	static GeneratedMember toZoned(String paramType, String expression, GeneratedMember... dependencies) {
		return toZonedBody(paramType, "return " + expression + ";", dependencies);
	}

	static GeneratedMember toZonedBody(String paramType, String body, GeneratedMember... dependencies) {
		return GeneratedMember.nullSafeMethod(ZONED, "dateTime_toZoned", paramType, body, dependencies);
	}

	static GeneratedMember fromZoned(String returnType, String name, String expression) {
		return GeneratedMember.nullSafeMethod(returnType, name, ZONED, "return " + expression + ";");
	}

	static GeneratedMember toText(String paramType, String expression) {
		return GeneratedMember.nullSafeMethod("String", "dateTime_toText", paramType, "return " + expression + ";");
	}

	static GeneratedMember toXml(String paramType, String expression, GeneratedMember... dependencies) {
		return toXmlBody(paramType, "return " + expression + ";", dependencies);
	}

	static GeneratedMember toXmlBody(String paramType, String body, GeneratedMember... dependencies) {
		return GeneratedMember.nullSafeMethod(XML, "dateTime_toXml", paramType, body, dependencies);
	}

	static GeneratedMember toXmlLexical(String paramType, String lexicalExpression) {
		return toXml(paramType, "dateTime_xmlLexical(" + lexicalExpression + ")", XML_LEXICAL);
	}

	static String format(String formatter, String value) {
		return FORMATTER + "." + formatter + ".format(" + value + ")";
	}
}
