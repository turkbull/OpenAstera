package net.sledge.mixin;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import dev.astera.AsteraClient;
import dev.astera.impl.manager.AsteraCommandDispatcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

@Mixin(CommandSuggestions.class)
public abstract class MixinCommandSuggestions {
    @Shadow private EditBox input;
    @Shadow private CompletableFuture<Suggestions> pendingSuggestions;
    @Shadow private SuggestionBox.Result currentParse;

    @Shadow public abstract void showSuggestions(boolean narrateFirstSuggestion);
    @Shadow public abstract void hide();

    @Inject(method = "updateCommandInfo()V", at = @At("HEAD"), cancellable = true)
    private void onUpdateCommandInfo(CallbackInfo ci) {
        if (this.input == null) return;
        String text = this.input.getValue();
        if (text == null) return;

        String prefix = AsteraClient.COMMAND_MANAGER.getPrefix();

        if (text.startsWith(prefix)) {
            ci.cancel();

            this.input.setSuggestion(null);
            this.currentParse = null;

            StringReader stringReader = new StringReader(text);
            int cursor = this.input.getCursorPosition();

            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.connection != null) {
                SuggestionContext provider = mc.player.connection.getSuggestionsProvider();
                ParseResults<SuggestionContext> parseResults =
                        AsteraCommandDispatcher.INSTANCE.getDispatcher().parse(stringReader, provider);

                CompletableFuture<Suggestions> suggestionsFuture =
                        AsteraCommandDispatcher.INSTANCE.getDispatcher().getCompletionSuggestions(parseResults, cursor);
                this.pendingSuggestions = suggestionsFuture;

                this.pendingSuggestions.thenAccept(suggestions -> {
                    if (suggestions != null && !suggestions.isEmpty()) {
                        this.showSuggestions(false);
                    } else {
                        this.hide();
                    }
                });
            }
        }
    }
}
