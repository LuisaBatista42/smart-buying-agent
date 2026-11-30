package com.smartbuying.agent.port;

import com.smartbuying.agent.dto.PurchaseIntent;

public interface PurchaseIntentGenerator {

    PurchaseIntent generatePurchaseIntent(String instructions, String input);
}