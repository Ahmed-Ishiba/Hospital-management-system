# Hospital-management-system

Programming final project for OOP course

## IMPORTANT DEV NOTICE

make sure to take a look at the dashboard metricprovider file because i need the metrics of patients doctors etc, so use the interface i designed
For example, once the pharmacy module is ready, its owner must implement MetricProvider like following:  
```
public class PharmacyMetricProvider implements MetricProvider {

    private final Repository<StockItem, String> stockRepository;

    public PharmacyMetricProvider(
            Repository<StockItem, String> stockRepository) {
        this.stockRepository = stockRepository;
    }

    @Override
    public Map<String, Object> getMetrics() {
        List<StockItem> lowStock = stockRepository.findAll()
                .stream()
                .filter(StockItem::isLow)
                .toList();

        return Map.of(
                "inventory.lowStock", lowStock
        );
    }
}
```

The report classes are now ready to receive data from the other modules. For example, once the billing module has a repository of payments, you can register a revenue report like this:

```
RevenueReport revenueReport = new RevenueReport(
        () -> paymentRepository.findAll()
                .stream()
                .map(payment -> new ReportRow(
                        payment.getPaidAt().toLocalDate(),
                        payment.getMethod().name(),
                        payment.getId(),
                        "Invoice: " + payment.getInvoiceId(),
                        payment.getAmount(),
                        "PAID"))
                .toList()
);

reportsPanel.registerReport(revenueReport);
```