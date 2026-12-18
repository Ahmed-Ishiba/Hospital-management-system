## Dev notes

for the authentication file this is how it works
```
                  LoginFrame
                      |
                      | username + password
                      v
                  AuthService
                      |
                      v
              Search for username
                      |
              +-------+-------+
              |               |
           Not found         Found
              |               |
              v               v
          Reject login    Check active status
                              |
                       +------+------+
                       |             |
                    Inactive       Active
                       |             |
                       v             v
                  Reject login   Verify password
                                      |
                               +------+------+
                               |             |
                            Incorrect      Correct
                               |             |
                               v             v
                          Reject login   Create Session
                                             |
                                             v
                                       Login successful
```