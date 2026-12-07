package sk.annotation.library.jam.processor.utils;

abstract public class MsgConstants {
	static final public String errorMethodParamWithReturnIsNotLast =  "Annotation @Return is acceptable on last param only";
	static final public String errorMethodParamBadType =  "Param with annotation @Return must has the same type as returnType";
	static final public String errorMethodParamReturnAndContext =  "Param with annotation @Return and @Context is not acceptable";
	static final public String errorInstanceFactorySignature =  "@InstanceFactory method must return the instance and accept at most one source param (plus @Context params)";
	static final public String errorInstanceFactoryNotCallable =  "@InstanceFactory method must be implemented and must not be private or static";
}
