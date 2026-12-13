plugins {
    id("com.android.asset-pack")
}

assetPack {
    packName.set("soundtrack_pack")
    dynamicDelivery {
        // Play télécharge la bande son après l'installation, sans compter dans
        // la taille de la fiche Store. Le jeu reste jouable sans musique.
        deliveryType.set("fast-follow")
    }
}
