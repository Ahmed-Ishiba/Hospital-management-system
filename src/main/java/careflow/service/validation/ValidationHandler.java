/* 
parent class for all validation handlers

implement chain of responsibility
*/

package careflow.service.validation;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;

public abstract class ValidationHandler {

    private ValidationHandler nextHandler;

    public ValidationHandler setNext(ValidationHandler nextHandler) {
        this.nextHandler = nextHandler;
        return nextHandler;
    }

    public OperationResult<Void> handle() {

        OperationResult<Void> result = validate();

        if (!result.isSuccessful()) {
            return result;
        }

        if (nextHandler != null) {
            return nextHandler.handle();
        }

        return result;
    }

    protected abstract OperationResult<Void> validate();

    protected OperationResult<Void> success() {
        return OperationResult.success(null,"Validation successful");
    }

    protected OperationResult<Void> failure(ResultCode code,String message) {
        return OperationResult.failure(code, message);
    }
}