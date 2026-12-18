/*
handles the permission checks 
*/
package careflow.service.validation;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.security.Permission;
import careflow.security.Session;

public class PermissionHandler extends ValidationHandler {

    private final Session session;
    private final Permission requiredPermission;
    public PermissionHandler(Session session,Permission requiredPermission) {
        if (session == null || requiredPermission == null) {
            throw new IllegalArgumentException("Session and permission cannot be null");
        }
        this.session = session;
        this.requiredPermission = requiredPermission;
    }
    @Override
    protected OperationResult<Void> validate() {
        try {
            session.require(requiredPermission);
            return success();
        } 
        catch (SecurityException exception) {
            return failure(ResultCode.NOT_AUTHORIZED,exception.getMessage());
        }
    }
}