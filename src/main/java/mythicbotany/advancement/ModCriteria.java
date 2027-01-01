package mythicbotany.advancement;

import org.moddingx.libx.annotation.registration.RegisterClass;

@RegisterClass(registry = "TRIGGER_TYPE")
public class ModCriteria {

    public static final AlfRepairTrigger alfRepair = new AlfRepairTrigger();
    public static final MjoellnirTrigger mjoellnir = new MjoellnirTrigger();
}
