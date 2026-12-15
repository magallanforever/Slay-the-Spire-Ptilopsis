package Ptilopsis.patches;

import Ptilopsis.cards.FreeExhaustCardMod;
import com.evacipated.cardcrawl.modthespire.lib.SpireInstrumentPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.utility.UseCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import javassist.CannotCompileException;
import javassist.expr.ExprEditor;
import javassist.expr.FieldAccess;

public final class RandomFormPatches {
    @SpirePatch(clz = GameActionManager.class, method = "getNextAction")
    public static class TurnDraw {
        @SpireInstrumentPatch
        public static ExprEditor Instrument() {
            return new ExprEditor() {
                @Override
                public void edit(FieldAccess field) throws CannotCompileException {
                    if (field.isReader() && field.getClassName().equals(AbstractPlayer.class.getName())
                            && field.getFieldName().equals("gameHandSize")) {
                        field.replace("{ $_ = Ptilopsis.powers.RandomFormPower.turnDraw($0, $proceed()); }");
                    }
                }
            };
        }
    }

    @SpirePatch(clz = UseCardAction.class, method = "update")
    public static class ExhaustGeneratedPowers {
        @SpireInstrumentPatch
        public static ExprEditor Instrument() {
            return new ExprEditor() {
                private boolean patchedPowerRemoval;

                @Override
                public void edit(FieldAccess field) throws CannotCompileException {
                    // The first type check handles the native Power removal. Keep subsequent checks intact.
                    if (!this.patchedPowerRemoval && field.isReader() && field.getClassName().equals(AbstractCard.class.getName())
                            && field.getFieldName().equals("type")) {
                        field.replace("{ $_ = Ptilopsis.patches.RandomFormPatches.dispositionType($0, this.exhaustCard); }");
                        this.patchedPowerRemoval = true;
                    }
                }
            };
        }
    }

    public static AbstractCard.CardType dispositionType(AbstractCard card, boolean exhaust) {
        // Route marked Powers through the normal Exhaust branch without changing their actual type.
        if (exhaust && card.type == AbstractCard.CardType.POWER && FreeExhaustCardMod.isGenerated(card)) {
            return AbstractCard.CardType.SKILL;
        }
        return card.type;
    }
}
