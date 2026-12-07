package sk.annotation.library.jam.processor.data.generator.row.datetime;

import sk.annotation.library.jam.processor.sourcewriter.GeneratedMember;
import sk.annotation.library.jam.processor.sourcewriter.JavaClassWriter;

/**
 * Code generator for one date-time type. Conversions between two types go through {@code ZonedDateTime};
 * text and {@code XMLGregorianCalendar} are produced directly, so that a value keeps its own ISO / XML form.
 * Each conversion is a null-safe protected method generated into the mapper (see {@link DateTimeMembers}).
 */
public class DateTimeType {
	private final String className;
	private GeneratedMember toZoned;
	private GeneratedMember fromZoned;  // null: the value is already a ZonedDateTime
	private GeneratedMember toText;
	private GeneratedMember toXml;
	private boolean subtypesAsSource = false;
	private boolean mutable = false;
	private boolean utilDate = false;

	DateTimeType(String className) {
		this.className = className;
	}

	DateTimeType toZoned(GeneratedMember member) {
		this.toZoned = member;
		return this;
	}

	DateTimeType fromZoned(GeneratedMember member) {
		this.fromZoned = member;
		return this;
	}

	DateTimeType toText(GeneratedMember member) {
		this.toText = member;
		return this;
	}

	DateTimeType toXml(GeneratedMember member) {
		this.toXml = member;
		return this;
	}

	DateTimeType subtypesAsSource() {
		this.subtypesAsSource = true;
		return this;
	}

	DateTimeType mutable() {
		this.mutable = true;
		return this;
	}

	DateTimeType utilDate() {
		this.utilDate = true;
		return this;
	}

	GeneratedMember getToZoned() {
		return toZoned;
	}

	public String getClassName() {
		return className;
	}

	public boolean isSubtypesAsSource() {
		return subtypesAsSource;
	}

	/** Same-type mapping has to create a copy. */
	public boolean isMutable() {
		return mutable;
	}

	/** {@code java.util.Date} or its {@code java.sql} subtype. */
	public boolean isUtilDate() {
		return utilDate;
	}

	public String generateToZoned(JavaClassWriter writer, String value) {
		return call(writer, toZoned, value);
	}

	public String generateFromZoned(JavaClassWriter writer, String zonedValue) {
		return fromZoned == null ? zonedValue : call(writer, fromZoned, zonedValue);
	}

	public String generateToText(JavaClassWriter writer, String value) {
		return call(writer, toText, value);
	}

	public String generateToXml(JavaClassWriter writer, String value) {
		return call(writer, toXml, value);
	}

	private String call(JavaClassWriter writer, GeneratedMember member, String value) {
		if (member == null) throw new IllegalStateException("Unsupported date-time conversion for " + className);
		writer.requireMember(member);
		return member.call(value);
	}
}
