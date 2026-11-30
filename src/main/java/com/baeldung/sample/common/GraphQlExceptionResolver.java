package com.baeldung.sample.common;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Maps domain exceptions to GraphQL error types.
 */
@Component
public class GraphQlExceptionResolver extends DataFetcherExceptionResolverAdapter {

    @Override
    protected GraphQLError resolveToSingleError(Throwable exception, DataFetchingEnvironment environment) {
        ErrorType errorType = classify(exception);
        if (errorType == null) {
            return null;
        }
        return GraphqlErrorBuilder.newError(environment)
                .errorType(errorType)
                .message(exception.getMessage())
                .build();
    }

    static ErrorType classify(Throwable exception) {
        return switch (exception) {
            case NotFoundException _ -> ErrorType.NOT_FOUND;
            case ValidationException _, ConflictException _ -> ErrorType.BAD_REQUEST;
            default -> null;
        };
    }

}
