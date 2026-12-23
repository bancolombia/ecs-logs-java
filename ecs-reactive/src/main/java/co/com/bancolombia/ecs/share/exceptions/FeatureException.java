package co.com.bancolombia.ecs.share.exceptions;

import co.com.bancolombia.ecs.domain.model.ExceptionLevel;

public class FeatureException extends RuntimeException{

    public FeatureException(String message,  String code, ExceptionLevel level) {
        super(message);
    }
}
