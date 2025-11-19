import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.Condition;

/* Squelette d'une solution avec un moniteur.
 * Il manque le moniteur (verrou + variables conditions).
 */
public class PhiloMon implements StrategiePhilo {

    // État d'un philosophe : pense, mange, demande ?
    private EtatPhilosophe[] etat;
    private Lock mon;
    private Condition attentefourchette;

    /****************************************************************/

    public PhiloMon (int nbPhilosophes) {
        this.mon = new ReentrantLock();
        this.etat = new EtatPhilosophe[nbPhilosophes];
        for (int i = 0; i < nbPhilosophes; i++) {
            etat[i] = EtatPhilosophe.Pense;
        }
        this.attentefourchette = mon.newCondition();
    }

    public void demanderFourchettes (int no) throws InterruptedException
    {
        mon.lock();
        etat[no] = EtatPhilosophe.Demande;
        while((etat[Main.PhiloGauche(no)] == EtatPhilosophe.Mange)||(etat[Main.PhiloDroite(no)] == EtatPhilosophe.Mange)){
            attentefourchette.await();
        }
        etat[no] = EtatPhilosophe.Mange;
        // j'ai les fourchettes G et D
        IHMPhilo.poser (Main.FourchetteGauche(no), EtatFourchette.AssietteDroite);
        IHMPhilo.poser (Main.FourchetteDroite(no), EtatFourchette.AssietteGauche);
        mon.unlock();
    }

    public void libererFourchettes (int no)
    {
        mon.lock();
        IHMPhilo.poser (Main.FourchetteGauche(no), EtatFourchette.Table);
        IHMPhilo.poser (Main.FourchetteDroite(no), EtatFourchette.Table);
        etat[no] = EtatPhilosophe.Pense;
        attentefourchette.signalAll();
        mon.unlock();
    }

    public String nom() {
        return "Moniteur";
    }

}

