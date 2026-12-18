/*
differs from the authservice bec it specifes what users are allowed what permissions
use enum map and enum set because each role has multiple permissions so we use enum set
and enum map so we map the roles and permissions together
*/

package careflow.security;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public class AuthorizationService {
    private final Map<Role, Set<Permission>> rolePermissions;
    public AuthorizationService() {
        rolePermissions = new EnumMap<>(Role.class);
        // Administrator
        rolePermissions.put(
                Role.ADMINISTRATOR,
                EnumSet.allOf(Permission.class)
        );
        // Receptionist
        rolePermissions.put(
                Role.RECEPTIONIST,
                EnumSet.of(
                        Permission.VIEW_DASHBOARD,
                        Permission.VIEW_PATIENTS,
                        Permission.MANAGE_PATIENTS,
                        Permission.VIEW_DOCTORS,
                        Permission.VIEW_APPOINTMENTS,
                        Permission.MANAGE_APPOINTMENTS,
                        Permission.VIEW_QUEUE,
                        Permission.MANAGE_QUEUE
                )
        );
        // Doctor
        rolePermissions.put(
                Role.DOCTOR,
                EnumSet.of(
                        Permission.VIEW_DASHBOARD,
                        Permission.VIEW_APPOINTMENTS,
                        Permission.VIEW_QUEUE,
                        Permission.VIEW_PATIENTS,
                        Permission.VIEW_MEDICAL_RECORDS,
                        Permission.MANAGE_MEDICAL_RECORDS
                )
        );
        // Pharmacist
        rolePermissions.put(
                Role.PHARMACIST,
                EnumSet.of(
                        Permission.VIEW_DASHBOARD,
                        Permission.VIEW_INVENTORY,
                        Permission.MANAGE_INVENTORY,
                        Permission.DISPENSE_MEDICATION
                )
        );
        // Accountant
        rolePermissions.put(
                Role.ACCOUNTANT,
                EnumSet.of(
                        Permission.VIEW_DASHBOARD,
                        Permission.VIEW_BILLING,
                        Permission.MANAGE_BILLING,
                        Permission.VIEW_REPORTS
                )
        );
    }
    public synchronized boolean hasPermission(User user,Permission permission) {
        if (user == null || !user.isActive() || permission == null) {
            return false;
        }
        Set<Permission> permissions =rolePermissions.get(user.getRole());
        return permissions != null && permissions.contains(permission);
    }

    public Set<Permission> getPermissions(Role role) {

        Set<Permission> permissions = rolePermissions.get(role);

        if (permissions == null) {
            return EnumSet.noneOf(Permission.class);
        }

        return EnumSet.copyOf(permissions);
    }
    
    //synchronized so they cannot read the map while another operation is replacing 
    //the roles permission
    public synchronized void updatePermissions(Role role,Set<Permission> permissions) {
        if (role == null || permissions == null) {
            throw new IllegalArgumentException(
                    "Role and permissions are required.");
        }

        if (role == Role.ADMINISTRATOR
                && !permissions.containsAll(
                        EnumSet.allOf(Permission.class))) {
            throw new IllegalArgumentException(
                    "The administrator role must retain all permissions.");
        }

        rolePermissions.put(
                role,
                permissions.isEmpty()
                        ? EnumSet.noneOf(Permission.class)
                        : EnumSet.copyOf(permissions));
    }


    public boolean isAuthorized(User user,Permission permission) {return hasPermission(user, permission);}
}