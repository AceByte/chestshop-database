package io.github.md5sha256.chestshopdatabase.gui.dialog;

import com.github.stefvanschie.inventoryframework.gui.type.ChestGui;
import io.github.md5sha256.chestshopdatabase.database.FindTaskFactory;
import io.github.md5sha256.chestshopdatabase.gui.FindState;
import io.github.md5sha256.chestshopdatabase.gui.ShopResultsGUI;
import io.github.md5sha256.chestshopdatabase.model.ShopType;
import io.github.md5sha256.chestshopdatabase.util.DialogUtil;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class FindDialog {

    @Nonnull
    private static DialogBase createMainPageBase(@Nullable ItemStack searchQuery, @Nonnull Set<ShopType> includedTypes) {
        var builder = DialogBase.builder(Component.text("Find ChestShops"))
                .canCloseWithEscape(true);
        
        // Add filter inputs for shop types
        List<DialogInput> inputs = Arrays.stream(ShopType.values())
                .map(type -> DialogInput.bool(type.name(), Component.text(type.displayName()))
                        .initial(includedTypes.contains(type))
                        .build())
                .toList();
        
        builder.inputs(inputs);
        
        if (searchQuery != null) {
            builder.body(List.of(DialogBody.item(searchQuery).build()));
        }
        
        return builder.build();
    }

    private static Dialog waitScreen() {
        return Dialog.create(factory -> factory
                .empty()
                .base(waitScreenBase())
                .type(DialogType.notice())
        );
    }

    private static DialogBase waitScreenBase() {
        return DialogBase.builder(Component.text("Chest Shop Query"))
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .canCloseWithEscape(true)
                .body(List.of(DialogBody.plainMessage(Component.text("Querying..."))))
                .build();
    }

    @Nonnull
    public static Dialog createMainPageDialog(
            @Nonnull FindState findState,
            @Nonnull FindTaskFactory taskFactory,
            @Nonnull ShopResultsGUI resultsGUI
    ) {
        DialogAction submitAction = DialogAction.customClick((view, audience) -> {
            // Apply filter changes from the view
            applyFilters(findState, view);
            
            audience.showDialog(waitScreen());
            if (!(audience instanceof Player player)) {
                return;
            }
            taskFactory.findTask(findState).whenComplete((res, ex) -> {
                audience.closeDialog();
                if (ex != null) {
                    ex.printStackTrace();
                    audience.sendMessage(Component.text("Internal error when querying shops!",
                            NamedTextColor.RED));
                    return;
                }
                if (res.isEmpty()) {
                    audience.sendMessage(Component.text("No shops found!", NamedTextColor.RED));
                    return;
                }
                Component title = Component.text("Shop results for " + findState.item().itemCode());
                ChestGui chestGui = resultsGUI.createGui(title, res, findState.item().itemStack());
                chestGui.show(player);
            });
        }, ClickCallback.Options.builder().uses(1).build());
        
        ActionButton submitButton = ActionButton.builder(Component.text("Submit Query"))
                .action(submitAction)
                .build();
        ActionButton exitButton = ActionButton.builder(Component.text("Exit"))
                .action(DialogUtil.CLOSE_DIALOG_ACTION)
                .build();
        
        List<ActionButton> actions = List.of(
                ActionButton.builder(Component.text("Sorting"))
                        .action(DialogUtil.openDialogAction(() -> SortDialog.createSortDialog(
                                findState,
                                () -> createMainPageDialog(findState, taskFactory, resultsGUI))))
                        .build(),
                submitButton
        );

        return Dialog.create(factory ->
                factory.empty()
                        .base(createMainPageBase(findState.item().itemStack(), findState.shopTypes()))
                        .type(DialogType.multiAction(actions)
                                .exitAction(exitButton)
                                .columns(2)
                                .build()));
    }
    
    private static void applyFilters(@Nonnull FindState findState, @Nonnull Dialog.View view) {
        Set<ShopType> included = EnumSet.noneOf(ShopType.class);
        for (ShopType shopType : ShopType.values()) {
            Boolean value = view.getBoolean(shopType.name());
            if (value != null && value) {
                included.add(shopType);
            }
        }
        findState.setShopTypes(included);
    }

}
