package net.rexbrx.mynt.resources;

import net.minecraft.resources.Identifier;

public class MyntIdentifier {

    public static Identifier fromNamespaceAndPath(String namespace, String location) {
        return Identifier.fromNamespaceAndPath(namespace, location);
    }

    public static Identifier fromVanillaNamespaceAndPath(String location) {
        return Identifier.fromNamespaceAndPath("minecraft", location);
    }

public static Identifier fromMyntNamespaceAndPath(String location) {
        return Identifier.fromNamespaceAndPath("mynt", location);
    }

    public static Identifier fromParse(String location) {
        return Identifier.parse(location);
    }
}
