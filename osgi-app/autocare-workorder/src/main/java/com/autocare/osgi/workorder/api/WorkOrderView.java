package com.autocare.osgi.workorder.api;
import java.math.BigDecimal;
import java.util.List;
public record WorkOrderView(long id,String plate,String service,String status,String diagnosis,
    BigDecimal quotation,Boolean approved,Long mechanicId,long elapsedSeconds,String qualityNotes,List<String> events) {}
