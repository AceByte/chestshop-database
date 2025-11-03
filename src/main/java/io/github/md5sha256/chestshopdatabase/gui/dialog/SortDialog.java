package io.github.md5sha256.chestshopdatabase.gui.dialog;

import io.github.md5sha256.chestshopdatabase.gui.FindState;
import io.github.md5sha256.chestshopdatabase.model.ShopAttribute;
import io.github.md5sha256.chestshopdatabase.util.DialogUtil;
import io.github.md5sha256.chestshopdatabase.util.SortDirection;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

public class SortDialog {

    public static Dialog createSortDialog(@Nonnull FindState findState,
                                          @Nonnull Supplier<Dialog> prevDialog) {
        var saveButton = ActionButton.builder(Component.text("Save"))
                .action(DialogAction.customClick(applySortingSettings(findState, prevDialog),
                        DialogUtil.DEFAULT_CALLBACK_OPTIONS))
                .tooltip(Component.text("Save sorting settings and return to previous menu"))
                .build();

        var backButton = ActionButton.builder(Component.text("Back"))
                .tooltip(Component.text("Return to previous menu without saving"))
                .action(DialogUtil.openDialogAction(prevDialog))
                .build();

        return Dialog.create(factory ->
                factory.empty().base(createConsolidatedSortingBase(findState))
                        .type(DialogType.confirmation(saveButton, backButton))
        );
    }

    @Nonnull
    private static DialogBase createConsolidatedSortingBase(@Nonnull FindState findState) {
        List<DialogInput> inputs = new ArrayList<>();
        
        // For each shop attribute, create a checkbox (enabled/disabled),
        // a dropdown (ascending/descending), and a number input (priority)
        var directionOptions = List.of(
                SingleOptionDialogInput.OptionEntry.create("ascending",
                        Component.text("Ascending", NamedTextColor.GREEN),
                        true),
                SingleOptionDialogInput.OptionEntry.create("descending",
                        Component.text("Descending", NamedTextColor.RED),
                        false)
        );
        
        for (ShopAttribute attribute : ShopAttribute.values()) {
            boolean isSelected = findState.selectedAttributes().contains(attribute);
            SortDirection currentDirection = findState.getSortDirection(attribute);
            int currentPriority = findState.getSortPriority(attribute);
            
            // Checkbox to enable/disable attribute
            inputs.add(DialogInput.bool(
                    attribute.name() + "_enabled",
                    Component.text(attribute.displayName() + " (Enable)")
            ).initial(isSelected).build());
            
            // Direction dropdown
            inputs.add(DialogInput.singleOption(
                    attribute.name() + "_direction",
                    Component.text(attribute.displayName() + " (Direction)"),
                    directionOptions
            ).initial(currentDirection == SortDirection.ASCENDING).build());
            
            // Priority number input
            inputs.add(DialogInput.numberRange(
                    attribute.name() + "_priority",
                    Component.text(attribute.displayName() + " (Priority)"),
                    0, 100
            ).initial((float) currentPriority).step(1f).build());
        }
        
        Component description = Component.text(
                "Configure sorting: Enable attributes, set direction (ascending/descending), " +
                "and set priority (higher = breaks ties first)");
        
        return DialogBase.builder(Component.text("Shop Sorting"))
                .body(List.of(DialogBody.plainMessage(description)))
                .inputs(inputs)
                .canCloseWithEscape(true)
                .build();
    }
    
    @Nonnull
    private static DialogActionCallback applySortingSettings(@Nonnull FindState findState,
                                                             @Nonnull Supplier<Dialog> prevDialog) {
        return (view, audience) -> {
            // Apply attribute selection
            for (ShopAttribute attribute : ShopAttribute.values()) {
                Boolean enabled = view.getBoolean(attribute.name() + "_enabled");
                if (enabled != null) {
                    if (enabled) {
                        findState.addShopAttributeMeta(attribute);
                    } else {
                        findState.clearShopAttributeMeta(attribute);
                    }
                }
            }
            
            // Apply sort directions and priorities only for enabled attributes
            for (ShopAttribute attribute : ShopAttribute.values()) {
                Boolean enabled = view.getBoolean(attribute.name() + "_enabled");
                // Only update direction and priority if attribute is enabled
                if (enabled != null && enabled) {
                    Boolean ascending = view.getBoolean(attribute.name() + "_direction");
                    if (ascending != null) {
                        findState.setSortDirection(attribute,
                                ascending ? SortDirection.ASCENDING : SortDirection.DESCENDING);
                    }
                    
                    Float priority = view.getFloat(attribute.name() + "_priority");
                    if (priority != null) {
                        findState.setSortPriority(attribute, Math.round(priority));
                    }
                }
            }
            
            audience.showDialog(prevDialog.get());
        };
    }

}
