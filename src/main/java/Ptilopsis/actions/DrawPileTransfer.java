package Ptilopsis.actions;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;

/** Native targeted retrieval rules for a card already selected from the draw pile. */
public final class DrawPileTransfer {
    private DrawPileTransfer() {
    }

    public static void takeCard(AbstractPlayer player, AbstractCard card) {
        if (player.hand.size() >= 10) {
            player.drawPile.moveToDiscardPile(card);
            player.createHandIsFullDialog();
        } else {
            player.drawPile.moveToHand(card, player.drawPile);
        }
    }
}
