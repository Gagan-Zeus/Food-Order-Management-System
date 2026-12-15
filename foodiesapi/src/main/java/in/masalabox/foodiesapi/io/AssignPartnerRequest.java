package in.masalabox.foodiesapi.io;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AssignPartnerRequest {
    private String name;
    private String email;
    private String password;
}
