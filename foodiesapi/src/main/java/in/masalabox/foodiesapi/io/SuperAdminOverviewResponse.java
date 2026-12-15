package in.masalabox.foodiesapi.io;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SuperAdminOverviewResponse {
    private long totalRestaurants;
    private long activeRestaurants;
    private long suspendedRestaurants;
    private long totalMenuItems;
    private long totalOrders;
    private double totalGmv;
    private double totalPlatformCommission;
}
