package de.learnlib.ralib.tools;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;

import com.google.gson.Gson;

import org.checkerframework.checker.nullness.qual.Nullable;

import de.learnlib.query.DefaultQuery;
import de.learnlib.ralib.automata.RegisterAutomaton;
import de.learnlib.ralib.automata.xml.RegisterAutomatonImporter;
import de.learnlib.ralib.data.Constants;
import de.learnlib.ralib.data.DataType;
import de.learnlib.ralib.data.DataValue;
import de.learnlib.ralib.equivalence.IOEquivalenceOracle;
import de.learnlib.ralib.equivalence.IOEquivalenceTest;
import de.learnlib.ralib.equivalence.IORandomWalk;
import de.learnlib.ralib.equivalence.IORandomWpEquivalenceOracle;
import de.learnlib.ralib.equivalence.IORandomWpEquivalenceOracle.Options;
import de.learnlib.ralib.equivalence.IOWpEquivalenceOracle;
import de.learnlib.ralib.smt.ConstraintSolver;
import de.learnlib.ralib.sul.DataWordSUL;
import de.learnlib.ralib.sul.SimulatorSUL;
import de.learnlib.ralib.theory.Theory;
import de.learnlib.ralib.tools.classanalyzer.TypedTheory;
import de.learnlib.ralib.tools.config.Configuration;
import de.learnlib.ralib.tools.config.ConfigurationException;
import de.learnlib.ralib.tools.config.ConfigurationOption;
import de.learnlib.ralib.words.PSymbolInstance;
import de.learnlib.ralib.words.ParameterizedSymbol;
import de.learnlib.statistic.Statistics;
import de.learnlib.statistic.StatisticsKey;
import de.learnlib.statistic.StatisticsService;
import net.automatalib.common.util.Pair;

public class IOTest implements RaLibTool {

    public static final String EQUIVALENCE_RANDOM_WALK = "random.walk";
    public static final String EQUIVALENCE_WP = "wp";
    public static final String EQUIVALENCE_RANDOM_WP = "random.wp";

    public static final String MODE_GENERATE_AND_RUN = "generate-and-run";
    public static final String MODE_WP_METRICS = "wp-metrics";

    private static final ConfigurationOption.StringOption OPTION_SPECIFICATION =
            new ConfigurationOption.StringOption("specification",
                    "XML file of the specification", null, false);

    private static final ConfigurationOption.StringOption OPTION_TARGET =
            new ConfigurationOption.StringOption("target",
                    "XML file of the target implementation", null, false);

    private static final ConfigurationOption.StringOption OPTION_MODE =
            new ConfigurationOption.StringOption("mode",
                    "Mode: %s (default), %s".formatted(MODE_GENERATE_AND_RUN, MODE_WP_METRICS), MODE_GENERATE_AND_RUN, false);

	protected static final ConfigurationOption.StringOption OPTION_EQUIVALENCE
    = new ConfigurationOption.StringOption("equivalence",
    "Equivalence Oracle: " + EQUIVALENCE_RANDOM_WALK + " (default), " +
            EQUIVALENCE_WP + ", or " + EQUIVALENCE_RANDOM_WP,
            EQUIVALENCE_RANDOM_WALK, true);

	protected static final ConfigurationOption.LongOption OPTION_RANDOM_SEED
	    = new ConfigurationOption.LongOption("random.seed", "Seed for RNG", 0L, true);


    protected static final ConfigurationOption<Level> OPTION_LOGGING_LEVEL
            = new ConfigurationOption<Level>("logging.level", "Log Level", Level.INFO, true) {

                @Override
                public Level parse(Configuration c) throws ConfigurationException {
                    if (!c.containsKey(this.getKey())) {
                        if (!this.isOptional()) {
                            throw new ConfigurationException("Missing config value for " + this.getKey());
                        }
                        return this.getDefaultValue();
                    }
                    Level lvl = Level.parse(c.getProperty(this.getKey()));
                    return lvl;
                }
            };

    protected static final ConfigurationOption.LongOption OPTION_TIMEOUT
    = new ConfigurationOption.LongOption("max.time.millis",
            "Maximal run time for experiment in milliseconds", -1L, true);

	protected static final ConfigurationOption.IntegerOption OPTION_MAX_ROUNDS
	    = new ConfigurationOption.IntegerOption("max.rounds",
	            "Maximum number of rounds", -1, true);

	protected static final ConfigurationOption.BooleanOption OPTION_CACHE_TESTS
	= new ConfigurationOption.BooleanOption("cache.tests",
	    "Cache test queries executed during CE analysis", false, true);

	protected static final ConfigurationOption.BooleanOption OPTION_RWALK_DRAW
	    = new ConfigurationOption.BooleanOption("rwalk.draw.uniform",
	            "Draw next input uniformly", null, false);

	protected static final ConfigurationOption.DoubleOption OPTION_RWALK_RESET_PROB
	    = new ConfigurationOption.DoubleOption("rwalk.prob.reset",
	            "Probability of performing reset instead of step", null, false);

	protected static final ConfigurationOption.DoubleOption OPTION_RWALK_FRESH_PROB
	    = new ConfigurationOption.DoubleOption("rwalk.prob.fresh",
	            "Probability of using a fresh data value", null, false);

	protected static final ConfigurationOption.LongOption OPTION_RWALK_MAX_RUNS
	    = new ConfigurationOption.LongOption("rwalk.max.runs",
	            "Maximum number of random walks", null, false);

	protected static final ConfigurationOption.IntegerOption OPTION_RWALK_MAX_DEPTH
	    = new ConfigurationOption.IntegerOption("rwalk.max.depth",
	            "Maximum length of each random walk", null, false);

	protected static final ConfigurationOption.BooleanOption OPTION_RWALK_SEED_TRANSITIONS
	    = new ConfigurationOption.BooleanOption("rwalk.seed.transitions",
	    "Use words from U (transitions) as prefixes for runs", false, true);

	protected static final ConfigurationOption.IntegerOption OPTION_RWP_MINIMUM_SIZE
	    = new ConfigurationOption.IntegerOption("rwp.min.size",
	            "Minimal size of random word", 1, true);

	protected static final ConfigurationOption.IntegerOption OPTION_RWP_RND_LENGTH
	    = new ConfigurationOption.IntegerOption("rwp.rnd.len",
	            "Random word expected length", 2, true);

	protected static final ConfigurationOption.IntegerOption OPTION_WP_KBOUND
    = new ConfigurationOption.IntegerOption("wp.k",
            "Difference in size between specification and input model", 2, true);

	protected static final ConfigurationOption.StringOption OPTION_TEACHERS
	    = new ConfigurationOption.StringOption("teachers",
	            "Teachers. Format: type:class + type:class + ...", null, false);

	protected static final ConfigurationOption.StringOption OPTION_CONSTANTS
	    = new ConfigurationOption.StringOption("constants",
	    		"Regular constants of form [{\"type\":typeA,\"value\":\"valueA\"}, ...]",
	    		null, true);
	  private static final ConfigurationOption[] OPTIONS = new ConfigurationOption[] {
			  OPTION_MODE,
			  OPTION_SPECIFICATION,
			  OPTION_TARGET,
		        OPTION_LOGGING_LEVEL,
		        OPTION_RANDOM_SEED,
		        OPTION_TEACHERS,
		        OPTION_MAX_ROUNDS,
		        OPTION_TIMEOUT,
		        OPTION_RWALK_FRESH_PROB,
		        OPTION_RWALK_RESET_PROB,
		        OPTION_RWALK_MAX_DEPTH,
		        OPTION_RWALK_MAX_RUNS,
		        OPTION_RWALK_SEED_TRANSITIONS,
		        OPTION_RWP_MINIMUM_SIZE,
		        OPTION_RWP_RND_LENGTH,
		        OPTION_WP_KBOUND
		    };

    protected Random random = null;

    protected int maxRounds = -1;

    protected long timeoutMillis = -1L;

    protected final Map<String, TypedTheory> teacherClasses = new HashMap<>();

    private final Map<DataType, Theory> teachers = new LinkedHashMap<DataType, Theory>();

    protected ConstraintSolver solver;

    protected String equivName = EQUIVALENCE_RANDOM_WALK;
	private RegisterAutomaton specModel;
	private Constants specConsts;
	private IOEquivalenceOracle ioEquivalenceOracle;
	private RegisterAutomaton sulModel;
	private DataWordSUL sulTest;
	private IOEquivalenceTest eqTest;

    private static final Random RANDOM = new Random();

	@Override
	public String description() {
		return """
				Tool for benchmarking equivalence oracle algorithms
				""";
	}

	@Override
	public String help() {
		 StringBuilder sb = new StringBuilder();
	        for (ConfigurationOption o : OPTIONS) {
	            sb.append(o.toString()).append("\n");
	        }
	        return sb.toString();
	}

	@Override
	public void setup(Configuration config) throws ConfigurationException {
		   config.list(System.out);

	        // random
	        Long seed = RANDOM.nextLong();
	        if (config.containsKey(OPTION_RANDOM_SEED.getKey())) {
	            seed = OPTION_RANDOM_SEED.parse(config);
	        }
	        System.out.println("RANDOM SEED=" + seed);
	        this.random = new Random(seed);
	        config.setProperty("__seed", "" + seed);

	        this.maxRounds = OPTION_MAX_ROUNDS.parse(config);
	        this.timeoutMillis = OPTION_TIMEOUT.parse(config);
	        this.equivName = OPTION_EQUIVALENCE.parse(config);

	        String[] parsed = OPTION_TEACHERS.parse(config).split("\\+", -1);
	        for (String s : parsed) {
	            Pair<String, TypedTheory> pair = parseTeacherConfig(s);
	            teacherClasses.put(pair.getFirst(), pair.getSecond());
	        }

	        this.solver = new ConstraintSolver();

	        // specification
	        String filename = OPTION_SPECIFICATION.parse(config);
	        FileInputStream fsi;
	        try {
	            fsi = new FileInputStream(filename);
	        } catch (FileNotFoundException ex) {
	            throw new ConfigurationException(ex.getMessage());
	        }
	        RegisterAutomatonImporter loader = new RegisterAutomatonImporter(fsi);
	        this.specModel = loader.getRegisterAutomaton();


	        ParameterizedSymbol[] inputSymbols = loader.getInputs().toArray(
	                new ParameterizedSymbol[]{});

	        specConsts = loader.getConstants();

	        // create teachers
	        for (final DataType t : loader.getDataTypes()) {
	            TypedTheory theory = teacherClasses.get(t.getName());
	            theory.setType(t);
	            teachers.put(t, theory);
	        }

	        // implementation
	        filename = OPTION_TARGET.parse(config);
	        try {
	            fsi = new FileInputStream(filename);
	        } catch (FileNotFoundException ex) {
	            throw new ConfigurationException(ex.getMessage());
	        }
	        loader = new RegisterAutomatonImporter(fsi);
	        this.sulModel = loader.getRegisterAutomaton();

	        // oracles
	        this.sulTest = new SimulatorSUL(sulModel, teachers, specConsts);
	        if (this.timeoutMillis > 0L) {
	           this.sulTest = new TimeOutSUL(this.sulTest, this.timeoutMillis);
	        }

	        boolean drawUniformly = OPTION_RWALK_DRAW.parse(config);
            double resetProbabilty = OPTION_RWALK_RESET_PROB.parse(config);
            double freshProbability = OPTION_RWALK_FRESH_PROB.parse(config);
            long maxTestRuns = OPTION_RWALK_MAX_RUNS.parse(config);
            int maxDepth = OPTION_RWALK_MAX_DEPTH.parse(config);
            boolean seedTransitions = OPTION_RWALK_SEED_TRANSITIONS.parse(config);
            int minimalSize = OPTION_RWP_MINIMUM_SIZE.parse(config);
            int rndLength = OPTION_RWP_RND_LENGTH.parse(config);
            int k = OPTION_WP_KBOUND.parse(config);

            Options options = new Options(random,
                    minimalSize,
                    rndLength,
                    drawUniformly,
                    freshProbability,
                    maxTestRuns);

            this.ioEquivalenceOracle = switch (this.equivName) {
            case AbstractToolWithRandomWalk.EQUIVALENCE_RANDOM_WALK ->
                new IORandomWalk(random,
                        sulTest,
                        drawUniformly, // do not draw symbols uniformly
                        resetProbabilty, // reset probability
                        freshProbability, // prob. of choosing a fresh data value
                        maxTestRuns, // 1000 runs
                        maxDepth, // max depth
                        specConsts,
                        false, // reset runs
                        seedTransitions,
                        teachers,
                        inputSymbols);
            case AbstractToolWithRandomWalk.EQUIVALENCE_WP ->
                new IOWpEquivalenceOracle(sulTest,
                        k,
                        teachers,
                        specConsts,
                        inputSymbols);
            case AbstractToolWithRandomWalk.EQUIVALENCE_RANDOM_WP ->
                new IORandomWpEquivalenceOracle(sulTest,
                        teachers,
                        specConsts,
                        options,
                        inputSymbols);
            default ->
                throw new ConfigurationException("Unknown equivalence oracle algorithm: " + this.equivName);
        };
        this.eqTest = new IOEquivalenceTest(specModel, teachers, specConsts, true, inputSymbols);
	}


    private Pair<String, TypedTheory> parseTeacherConfig(String config)
            throws ConfigurationException {
        try {
            String[] parts = config.trim().split(":", -1);
            Class<?> cl = Class.forName(parts[1].trim());

            TypedTheory th = (TypedTheory) cl.getDeclaredConstructor().newInstance();
            String t = parts[0].trim();
            return Pair.of(t, th);

        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | NoSuchMethodException | InvocationTargetException ex) {
            throw new ConfigurationException(ex.getMessage());
        }
    }

    protected DataValue[] parseDataValues(String gsonDataValueArray, Map<String, DataType> typeMap) {
    	Gson gson = new Gson();
    	GsonDataValue[] gDvs = gson.fromJson(gsonDataValueArray, GsonDataValue[].class);
    	DataValue[] dataValues = new DataValue[gDvs.length];
    	for (int i = 0; i < gDvs.length; i++) {
    		DataType type = typeMap.get(gDvs[i].type);
    		dataValues[i] = gDvs[i].toDataValue(type);
    	}

    	return dataValues;
    }

    static class GsonDataValue {
    	public String type;
    	public String value;

    	public DataValue toDataValue(DataType type) {
    		if (type.getName().compareTo(this.type) != 0) {
    			throw new RuntimeException("Type name mismatch");
    		}
        	DataValue dv = new DataValue(type, new BigDecimal(value));
        	return dv;
    	}
    }

	@Override
	public void run() throws RaLibToolException {
		 System.out.println("=============================== START ===============================");

	     final StatisticsService statistics = Statistics.getService();
	     final StatisticsKey runTime = new StatisticsKey("overall execution time");
	     System.out.println("---SPECIFICATION---");
	     System.out.println(specModel);
	     System.out.println("----------------------------------------------------");
	     System.out.println("Spec. Locations: " + specModel.getStates().size());
	     System.out.println("Spec. Transitions: " + specModel.getTransitions().size());
	     System.out.println("Spec. Registers: " + specModel.getRegisters().size());
	     System.out.println("Constants: " + specConsts.size());

	     System.out.println("---TARGET---");
	     System.out.println(sulModel);
	     System.out.println("----------------------------------------------------");
	     System.out.println("Target Locations: " + sulModel.getStates().size());
	     System.out.println("Target Transitions: " + sulModel.getTransitions().size());
	     System.out.println("Target Registers: " + sulModel.getRegisters().size());

	     statistics.startOrResumeClock(runTime);

	     @Nullable DefaultQuery<PSymbolInstance, Boolean> ce = this.ioEquivalenceOracle.findCounterExample(specModel, new ArrayList<>());
	     statistics.pauseClock(runTime);
	     boolean hasCE = this.eqTest.findCounterExample(sulModel, new ArrayList<>()) != null;

	     System.out.println("---STATISTICS---");
	     System.out.println("Found CE: " + (ce != null));
	     System.out.println("EQ test found CE: " + hasCE);
	     System.out.println("Tests: " + sulTest.getResets());
	     System.out.println("Inputs: " + sulTest.getInputs());
	     System.out.println(statistics.print());

	}
}
