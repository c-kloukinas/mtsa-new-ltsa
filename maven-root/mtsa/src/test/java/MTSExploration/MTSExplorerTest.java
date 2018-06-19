package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.Strategy.ExplorationStrategy;
import MTSExploration.Strategy.OptimisticControllerStrategy;
import MTSExploration.World.World;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.FluentPropositionalVariable;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.exploration.knowledge.Knowledge;
import ltsa.lts.EmptyLTSOuput;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class MTSExplorerTest {


    private MTSImpl<Long, String>[] createKnowledgeMachines()
    {
        //MTS_MAPA = ({este?, cruzar?, oeste?, esperar?} -> MTS_MAPA).
        MTSImpl<Long, String> mts_mapa = new MTSImpl<>(0L);
        mts_mapa.addAction("este");
        mts_mapa.addAction("cruzar");
        mts_mapa.addAction("oeste");
        mts_mapa.addAction("esperar");
        mts_mapa.addTransition(0L, "este", 0L, MTS.TransitionType.MAYBE);
        mts_mapa.addTransition(0L, "cruzar", 0L, MTS.TransitionType.MAYBE);
        mts_mapa.addTransition(0L, "oeste", 0L, MTS.TransitionType.MAYBE);
        mts_mapa.addTransition(0L, "esperar", 0L, MTS.TransitionType.MAYBE);

        /*
        MTS_PUENTE = (abrir? -> MTS_PUENTE_ABIERTO | cerrar?->MTS_PUENTE),
        MTS_PUENTE_ABIERTO = (cerrar?->MTS_PUENTE | cruzar? -> MTS_PUENTE_ABIERTO | abrir?->MTS_PUENTE_ABIERTO).
        */
        MTSImpl<Long, String> mts_puente = new MTSImpl<>(0L);
        mts_puente.addState(1L);
        mts_puente.addAction("abrir");
        mts_puente.addAction("cruzar");
        mts_puente.addAction("cerrar");
        mts_puente.addTransition(0L, "abrir", 1L, MTS.TransitionType.MAYBE);
        mts_puente.addTransition(0L, "cerrar", 0L, MTS.TransitionType.MAYBE);
        mts_puente.addTransition(1L, "cerrar", 0L, MTS.TransitionType.MAYBE);
        mts_puente.addTransition(1L, "cruzar", 1L, MTS.TransitionType.MAYBE);
        mts_puente.addTransition(1L, "abrir", 1L, MTS.TransitionType.MAYBE);

        /*
        MTS_TURNOS = ({este?, oeste?, cruzar?, esperar?} -> MTS_TURNO_NO_CONTROLABLE),
        MTS_TURNO_NO_CONTROLABLE = ({abrir?, cerrar?}->MTS_TURNO_CONTROLABLE).
        */
        MTSImpl<Long, String> mts_turnos = new MTSImpl<>(0L);
        mts_turnos.addState(1L);
        mts_turnos.addAction("este");
        mts_turnos.addAction("cruzar");
        mts_turnos.addAction("oeste");
        mts_turnos.addAction("esperar");
        mts_turnos.addAction("abrir");
        mts_turnos.addAction("cerrar");
        mts_turnos.addTransition(0L, "este", 1L, MTS.TransitionType.MAYBE);
        mts_turnos.addTransition(0L, "cruzar", 1L, MTS.TransitionType.MAYBE);
        mts_turnos.addTransition(0L, "oeste", 1L, MTS.TransitionType.MAYBE);
        mts_turnos.addTransition(0L, "esperar", 1L, MTS.TransitionType.MAYBE);
        mts_turnos.addTransition(1L, "abrir", 0L, MTS.TransitionType.MAYBE);
        mts_turnos.addTransition(1L, "cerrar", 0L, MTS.TransitionType.MAYBE);

        MTSImpl[] knowledge_machines = new MTSImpl[3];
        knowledge_machines[0] = mts_mapa;
        knowledge_machines[1] = mts_puente;
        knowledge_machines[2] = mts_turnos;
        return knowledge_machines;
    }

    private World createWorld()
    {
        /*
        MAPA = M1,
        M1 = (este -> M2 | esperar -> M1),
        M2 = (cruzar -> M3 | oeste -> M1 | esperar -> M2),
        M3 = (este -> M4 | cruzar -> M2 | esperar -> M3),
        M4 = (oeste -> M3 | esperar -> M4).
        */
        LTS<Long, String> mapa = new LTSImpl<>(0L);
        mapa.addState(1L);
        mapa.addState(2L);
        mapa.addState(3L);
        mapa.addAction("este");
        mapa.addAction("oeste");
        mapa.addAction("cruzar");
        mapa.addAction("esperar");
        mapa.addTransition(0L, "este", 1L);
        mapa.addTransition(0L, "esperar", 0L);
        mapa.addTransition(1L, "cruzar", 2L);
        mapa.addTransition(1L, "oeste", 0L);
        mapa.addTransition(1L, "esperar", 1L);
        mapa.addTransition(2L, "este", 3L);
        mapa.addTransition(2L, "cruzar", 1L);
        mapa.addTransition(2L, "esperar", 2L);
        mapa.addTransition(3L, "oeste", 2L);
        mapa.addTransition(3L, "esperar", 3L);

        /*
        PUENTE = PUENTE_CERRADO,
        PUENTE_CERRADO = (abrir -> PUENTE_ABIERTO | cerrar -> PUENTE_CERRADO),
        PUENTE_ABIERTO = (abrir -> PUENTE_ABIERTO | cruzar -> PUENTE_ABIERTO | cerrar -> PUENTE_CERRADO).
         */
        LTS<Long, String> puente = new LTSImpl<>(0L);
        puente.addState(1L);
        puente.addAction("abrir");
        puente.addAction("cruzar");
        puente.addAction("cerrar");
        puente.addTransition(0L, "abrir", 1L);
        puente.addTransition(0L, "cerrar", 0L);
        puente.addTransition(1L, "cerrar", 0L);
        puente.addTransition(1L, "cruzar", 1L);
        puente.addTransition(1L, "abrir", 1L);

        /*
        TURNOS = TURNO_CONTROLABLE,
        TURNO_CONTROLABLE = ({este, oeste, cruzar, esperar} -> TURNO_NO_CONTROLABLE),
        TURNO_NO_CONTROLABLE = ({abrir, cerrar}->TURNO_CONTROLABLE).
        */
        LTS<Long, String> turnos = new LTSImpl<>(0L);
        turnos.addState(1L);
        turnos.addAction("este");
        turnos.addAction("cruzar");
        turnos.addAction("oeste");
        turnos.addAction("esperar");
        turnos.addAction("abrir");
        turnos.addAction("cerrar");
        turnos.addTransition(0L, "este", 1L);
        turnos.addTransition(0L, "cruzar", 1L);
        turnos.addTransition(0L, "oeste", 1L);
        turnos.addTransition(0L, "esperar", 1L);
        turnos.addTransition(1L, "abrir", 0L);
        turnos.addTransition(1L, "cerrar", 0L);


        LTS<Long, String>[] world_machines = new LTS[3];
        world_machines[0] = mapa;
        world_machines[1] = puente;
        world_machines[2] = turnos;

        Set<String> controllableActions = new HashSet<>();
        controllableActions.add("este");
        controllableActions.add("oeste");
        controllableActions.add("esperar");
        controllableActions.add("cruzar");

        return new World(world_machines, new String[3], controllableActions, 3);
    }

    private GRControllerGoal<String> createGoal()
    {
        /*
        fluent F_Abrir = <abrir, cerrar>
        assert A_Abrir = F_Abrir
         */
        Set<Symbol> f_abrir_initiating = new HashSet<>();
        f_abrir_initiating.add(new SingleSymbol("abrir"));
        Set<Symbol> f_abrir_terminating = new HashSet<>();
        f_abrir_terminating.add(new SingleSymbol("cerrar"));
        Fluent f_abrir = new FluentImpl("F_Abrir", f_abrir_initiating, f_abrir_terminating, false );

        FluentPropositionalVariable assumption = new FluentPropositionalVariable(f_abrir);

        /*
        fluent F_Cruzar = <cruzar, Controllable_puente\{cruzar}>
        assert A_Cruzar = F_Cruzar
         */
        Set<Symbol> f_cruzar_initiating = new HashSet<>();
        f_cruzar_initiating.add(new SingleSymbol("cruzar"));
        Set<Symbol> f_cruzar_terminating = new HashSet<>();
        f_cruzar_terminating.add(new SingleSymbol("este"));
        f_cruzar_terminating.add(new SingleSymbol("esperar"));
        f_cruzar_terminating.add(new SingleSymbol("oeste"));

        Fluent f_cruzar = new FluentImpl("F_Cruzar", f_abrir_initiating, f_abrir_terminating, false );

        FluentPropositionalVariable guarantee = new FluentPropositionalVariable(f_cruzar);

        //set Controllable_puente = {este, oeste, cruzar, esperar}
        Set<String> controllableActions = new HashSet<>();
        controllableActions.add("este");
        controllableActions.add("oeste");
        controllableActions.add("esperar");
        controllableActions.add("cruzar");

        /*
        controllerSpec GOAL_PUENTE = {
        assumption = {A_Abrir}
        liveness = {A_Cruzar}
        controllable = {Controllable_puente}
        }
         */
        GRControllerGoal<String> goal = new GRControllerGoal<>();
        goal.setControllableActions(controllableActions);
        goal.addAssume(assumption);
        goal.addGuarantee(guarantee);
        return goal;
    }

    /**
     * Crea el ejemplo puenteCorrectoCorto.lts
     * @return
     */
    private MTSExplorer createExplorer()
    {
        MTSImpl<Long, String>[] knowledge_machines = createKnowledgeMachines();

        Long[] world_initial_states = new Long[3];
        world_initial_states[0] = 0L;
        world_initial_states[1] = 0L;
        world_initial_states[2] = 0L;

        MTSKnowledge knowledge = new MTSKnowledge(knowledge_machines, new String[3], world_initial_states, 3);

        World world = createWorld();

        GRControllerGoal<String> goal = createGoal();

        ExplorationStrategy strategy = new OptimisticControllerStrategy(knowledge, goal);

        MTS<Long, String>[] model_machines = new MTS[3];
        for(int i = 0; i < knowledge_machines.length; i++)
            model_machines[i] = knowledge_machines[i].copy();

        MTSModel model = new MTSModel(model_machines, model_machines.length);

        /*
        exploration PUENTE_CON_SALIDA = {
        environment = {MAPA, PUENTE, TURNOS},
        model = {MTS_MAPA, MTS_PUENTE, MTS_TURNOS},
        goal = {GOAL_PUENTE}
        }
         */
        return new MTSExplorer(world, knowledge, goal, model, strategy);
    }

    @Test
    public void resetTest()
    {
        MTSImpl<Long, String>[] knowledge_machines = createKnowledgeMachines();

        Long[] world_initial_states = new Long[3];
        world_initial_states[0] = 0L;
        world_initial_states[1] = 0L;
        world_initial_states[2] = 0L;

        MTSKnowledge knowledge = new MTSKnowledge(knowledge_machines, new String[3], world_initial_states, 3 );

        World world = createWorld();

        GRControllerGoal<String> goal = createGoal();

        ExplorationStrategy strategy = new OptimisticControllerStrategy(knowledge, goal);

        MTS<Long, String>[] model_machines = new MTS[3];
        for(int i = 0; i < knowledge_machines.length; i++)
            model_machines[i] = knowledge_machines[i].copy();

        MTSModel model = new MTSModel(model_machines, model_machines.length);

        MTSExplorer explorer = new MTSExplorer(world, knowledge, goal, model, strategy);

        Long[] worldStates = new Long[]{0L,0L,0L};
        Long[] knowledgeStates = new Long[]{1L,2L,2L};
        System.out.println(Arrays.toString(explorer.getLastVisitedStates()));
        assert Arrays.equals(explorer.getLastVisitedStates(), knowledgeStates);
        assert Arrays.equals(knowledge.getCurrentStates(), knowledgeStates);
        assert Arrays.equals(world.getCurrentStates(), worldStates);

        explorer.explore();

        assert !Arrays.equals(knowledgeStates, explorer.getLastVisitedStates());
        assert !Arrays.equals(knowledge.getCurrentStates(), knowledgeStates);
        assert !Arrays.equals(world.getCurrentStates(), worldStates);

        explorer.reset();

        assert Arrays.equals(explorer.getLastVisitedStates(), knowledgeStates);
        assert Arrays.equals(knowledge.getCurrentStates(), knowledgeStates);
        assert Arrays.equals(world.getCurrentStates(), worldStates);
    }


    @Test
    public void traceTest()
    {
        MTSExplorer explorer = createExplorer();

        assert explorer.getCurrentTrace().size() == 0;
        explorer.explore();
        assert explorer.getCurrentTrace().size() == 1;
        explorer.explore();
        assert explorer.getCurrentTrace().size() == 2;
        explorer.reset();
        assert explorer.getCurrentTrace().size() == 0;
    }

    @Test
    public void testAvailableActions()
    {
        MTSImpl<Long, String>[] knowledge_machines = createKnowledgeMachines();

        Long[] world_initial_states = new Long[3];
        world_initial_states[0] = 0L;
        world_initial_states[1] = 0L;
        world_initial_states[2] = 0L;

        MTSKnowledge knowledge = new MTSKnowledge(knowledge_machines, new String[3], world_initial_states, 3 );

        World world = createWorld();

        GRControllerGoal<String> goal = createGoal();

        ExplorationStrategy strategy = new OptimisticControllerStrategy(knowledge, goal);

        MTS<Long, String>[] model_machines = new MTS[3];
        for(int i = 0; i < knowledge_machines.length; i++)
            model_machines[i] = knowledge_machines[i].copy();

        MTSModel model = new MTSModel(model_machines, model_machines.length);

        MTSExplorer explorer = new MTSExplorer(world, knowledge, goal, model, strategy);

        Set<String> availableActionsPreviousStep = explorer.getAvailableActions();
        Long[] currentStatesPreviousStep = explorer.getLastVisitedStates();
        while(explorer.explorationStep(new EmptyLTSOuput()).equals(MTSControlProblemAnswer.SOME))
        {
            //La accion ejecutada pertenecia a las disponibles
            assert availableActionsPreviousStep.contains(explorer.getLastExecutedAction());

            //TODO: ver que mas puedo agregar aca
        }
    }
}
