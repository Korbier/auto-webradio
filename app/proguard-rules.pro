# Règles R8 de la release (#111).
# Media3, Coil, OkHttp et Compose fournissent leurs règles consommateur dans leurs AAR.
# Le service est instancié par le système depuis le manifeste : conservé par les règles AAPT générées.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
# ZappingPlayer repère les événements du lecteur par le nom de leur méthode (mandataire java.lang.reflect.Proxy) :
# sans cette règle R8 renomme les méthodes de Player.Listener et le titre/artiste ICY n'est plus republié.
-keepclassmembernames interface androidx.media3.common.Player$Listener { *; }
