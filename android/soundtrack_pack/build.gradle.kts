plugins {
    id("com.android.asset-pack")
}

assetPack {
    packName.set("soundtrack_pack")
    dynamicDelivery {
        // La bande son est disponible dès le lancement, comme les assets de base.
        deliveryType.set("install-time")
    }
}
