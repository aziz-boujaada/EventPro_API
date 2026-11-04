package org.example.eventpro.Utils;

import org.example.eventpro.Enums.DiscountType;
import org.example.eventpro.Exception.InvalidValueException;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PromotionUtils {

    private PromotionUtils(){}

    public static BigDecimal calculReduction(
            DiscountType discountType,
            BigDecimal discountValue ,
            BigDecimal totalAmount
    ){

        if(discountType == DiscountType.FIXED_AMOUNT){
            return  totalAmount.subtract(discountValue).max(BigDecimal.ZERO);
        } else if (discountType == DiscountType.PERCENTAGE) {
            BigDecimal reduction =
                    totalAmount.multiply(discountValue)
                            .divide(BigDecimal.valueOf(100) , 2 , RoundingMode.HALF_UP)  ;

            return  totalAmount.subtract(reduction);
        }

        throw new InvalidValueException("discount type invalid");
    }
}
