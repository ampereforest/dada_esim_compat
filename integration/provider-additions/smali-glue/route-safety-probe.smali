# Route-safety probe glue for a built provider APK whose DadaEsimBridgeService source is not published.
# Both preflight entry points construct the one Java probe from
# app/src/main/java/im/angry/openeuicc/ui/RouteChoiceSafety.java, so they share one SIM-state rule.
# Replace the existing method bodies in the disassembled classes (same signatures), keep every
# other method byte-identical, and add RouteChoiceSafety{,$Probe,$SystemProbe} built from source.

# --- im/angry/openeuicc/service/DadaEsimBridgeService.smali ---
.method private final safetyProbe()Lim/angry/openeuicc/ui/RouteChoiceSafety$Probe;
    .registers 2

    new-instance v0, Lim/angry/openeuicc/ui/RouteChoiceSafety$SystemProbe;

    invoke-direct {v0, p0}, Lim/angry/openeuicc/ui/RouteChoiceSafety$SystemProbe;-><init>(Landroid/content/Context;)V

    check-cast v0, Lim/angry/openeuicc/ui/RouteChoiceSafety$Probe;

    return-object v0
.end method

# --- im/angry/openeuicc/ui/DadaRouteChoiceActivity$Companion.smali ---
# Source twin: DadaRouteChoiceActivity.kt companion safetyProbe(context).
.method private final safetyProbe(Landroid/content/Context;)Lim/angry/openeuicc/ui/RouteChoiceSafety$Probe;
    .registers 3

    new-instance v0, Lim/angry/openeuicc/ui/RouteChoiceSafety$SystemProbe;

    invoke-direct {v0, p1}, Lim/angry/openeuicc/ui/RouteChoiceSafety$SystemProbe;-><init>(Landroid/content/Context;)V

    check-cast v0, Lim/angry/openeuicc/ui/RouteChoiceSafety$Probe;

    return-object v0
.end method
