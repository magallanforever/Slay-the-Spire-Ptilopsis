package Ptilopsis.actions;

import Ptilopsis.cards.Offline;
import Ptilopsis.threads.effects.OfflineThreadEffect;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import java.util.List;

public final class OfflineAction extends SelectHandCardsAction {
    private final int maxCards;
    private final String threadName;
    private final int blockOnDestruct;

    public OfflineAction(AbstractPlayer player, int maxCards, String threadName, int blockOnDestruct) {
        super(player);
        this.maxCards = maxCards;
        this.threadName = threadName;
        this.blockOnDestruct = blockOnDestruct;
    }

    @Override
    protected int selectionLimit() {
        return this.maxCards;
    }

    @Override
    protected String selectionPrompt() {
        return CardCrawlGame.languagePack.getCardStrings(Offline.ID).EXTENDED_DESCRIPTION[0];
    }

    @Override
    protected void onCardsSelected(List<AbstractCard> selectedCards) {
        if (selectedCards.isEmpty()) { return; }
        OfflineThreadEffect effect = new OfflineThreadEffect(this.threadName, selectedCards, this.blockOnDestruct);
        for (AbstractCard card : selectedCards) {
            this.player.hand.moveToExhaustPile(card);
        }
        CardCrawlGame.dungeon.checkForPactAchievement();
        addToBot(new ThreadCommandAction(this.player, ThreadCommandAction.Command.INSTALL_READ_ONLY, effect));
    }
}
