import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.Condition;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/** Stratégie équitable FIFO pour le problème des philosophes.
 * - Chaque philosophe possède sa condition d'attente.
 * - Une file FIFO mémorise l'ordre d'arrivée des demandeurs.
 * - On ne réveille que le premier DEMANDEUR éligible (compatibilité locale),
 *   ce qui garantit l'absence de famine tout en respectant l'antériorité.
 */
public class PhiloEquitable implements StrategiePhilo {

    private final int n;
    private final Lock mon;
    private final Condition[] ok;           // condition individuelle par philosophe
    private final EtatPhilosophe[] etat;    // Pense / Demande / Mange
    private final Deque<Integer> file;      // file FIFO des demandeurs
    private final boolean[] enFile;         // pour éviter les doublons dans la file

    public PhiloEquitable(int nbPhilosophes) {
        this.n = nbPhilosophes;
        this.mon = new ReentrantLock();
        this.ok = new Condition[n];
        this.etat = new EtatPhilosophe[n];
        this.file = new ArrayDeque<>();
        this.enFile = new boolean[n];
        for (int i = 0; i < n; i++) {
            ok[i] = mon.newCondition();
            etat[i] = EtatPhilosophe.Pense;
            enFile[i] = false;
        }
    }

    /* Helpers pour la lisibilité */
    private int gauche(int i)  { return Main.PhiloGauche(i); }
    private int droite(int i)  { return Main.PhiloDroite(i); }

    /** Vérifie si i peut manger (aucun voisin ne mange). */
    private boolean peutManger(int i) {
        return etat[gauche(i)] != EtatPhilosophe.Mange
            && etat[droite(i)] != EtatPhilosophe.Mange;
    }

    /** i est-il le premier éligible dans la file (personne d'AVANT lui n'est éligible) ? */
    private boolean estPremierEligible(int i) {
        for (int j : file) {
            if (j == i) return true;        // on a atteint i, personne avant n'était éligible
            if (peutManger(j)) return false; // quelqu'un avant i est éligible → i doit attendre
        }
        return false; // i n'est pas dans la file (ne devrait pas arriver si on l'y a mis)
    }

    /** Réveille (au plus) le premier demandeur ÉLIGIBLE de la file. */
    private void reveillerPremierEligible() {
        for (int j : file) {
            if (peutManger(j)) {
                ok[j].signal();             // réveil ciblé, pas de signalAll()
                break;
            }
        }
    }

    @Override
    public void demanderFourchettes(int no) throws InterruptedException {
        mon.lock();
        try {
            etat[no] = EtatPhilosophe.Demande;
            if (!enFile[no]) {
                file.addLast(no);
                enFile[no] = true;
            }
            // Attendre jusqu’à être le PREMIER ÉLIGIBLE (équité FIFO + compatibilité locale)
            while (!(peutManger(no) && estPremierEligible(no))) {
                ok[no].await(); // spurious wake-ups gérées par la boucle
            }

            // Sortie d'attente : no est premier éligible → il consomme sa place
            file.removeFirst();     // forcément en tête car premier éligible
            enFile[no] = false;

            etat[no] = EtatPhilosophe.Mange;
            // Prise des fourchettes (affichage optionnel)
            IHMPhilo.poser(Main.FourchetteGauche(no), EtatFourchette.AssietteDroite);
            IHMPhilo.poser(Main.FourchetteDroite(no), EtatFourchette.AssietteGauche);
        } finally {
            mon.unlock();
        }
    }

    @Override
    public void libererFourchettes(int no) {
        mon.lock();
        try {
            // Repose les fourchettes (affichage optionnel)
            IHMPhilo.poser(Main.FourchetteGauche(no), EtatFourchette.Table);
            IHMPhilo.poser(Main.FourchetteDroite(no), EtatFourchette.Table);

            etat[no] = EtatPhilosophe.Pense;

            // Réveiller au plus un : le premier DEMANDEUR éligible dans la file
            reveillerPremierEligible();
        } finally {
            mon.unlock();
        }
    }

    @Override
    public String nom() {
        return "Moniteur";
    }
}
