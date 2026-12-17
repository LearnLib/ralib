/*
 * Copyright (C) 2014-2015 The LearnLib Contributors
 * This file is part of LearnLib, http://www.learnlib.de/.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.learnlib.ralib.tools;

import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;

import com.google.gson.Gson;

import de.learnlib.ralib.data.DataType;
import de.learnlib.ralib.data.DataValue;
import de.learnlib.ralib.smt.ConstraintSolver;
import de.learnlib.ralib.tools.classanalyzer.TypedTheory;
import de.learnlib.ralib.tools.config.Configuration;
import de.learnlib.ralib.tools.config.ConfigurationException;
import de.learnlib.ralib.tools.config.ConfigurationOption;
import net.automatalib.common.util.Pair;

/**
 *
 * @author falk
 */
public abstract class AbstractToolWithRandomWalk implements RaLibTool {
    public static final String LEARNER_SLLAMBDA = "sllambda";
    public static final String LEARNER_SLSTAR = "slstar";
    public static final String LEARNER_RADT = "sldt";
    public static final String LEARNER_SLLAMBDAEQ = "sllambdaeq";

    public static final String EQUIVALENCE_NONE = "none";
    public static final String EQUIVALENCE_RANDOM_WALK = "random.walk";
    public static final String EQUIVALENCE_WP = "wp";
    public static final String EQUIVALENCE_RANDOM_WP = "random.wp";

    protected static final ConfigurationOption.StringOption OPTION_LEARNER
            = new ConfigurationOption.StringOption("learner",
            "Learning Algorithm: " + LEARNER_SLSTAR + " (default) or " +
                    LEARNER_RADT + " or " + LEARNER_SLLAMBDA, LEARNER_SLSTAR, true);

    protected static final ConfigurationOption.StringOption OPTION_EQUIVALENCE
            = new ConfigurationOption.StringOption("equivalence",
            "Equivalence Oracle: " + EQUIVALENCE_NONE + " (default), " +
                    EQUIVALENCE_WP + ", " + EQUIVALENCE_RANDOM_WALK + ", or " + EQUIVALENCE_RANDOM_WP,
                    EQUIVALENCE_NONE, true);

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

    protected static final ConfigurationOption.BooleanOption OPTION_USE_CEOPT
            = new ConfigurationOption.BooleanOption("use.ceopt",
                    "Use counterexample optimizers", Boolean.FALSE, true);

    protected static final ConfigurationOption.BooleanOption OPTION_USE_FRESH_VALUES
            = new ConfigurationOption.BooleanOption("use.fresh",
                    "Allow fresh values in output", Boolean.FALSE, true);

    protected static final ConfigurationOption.BooleanOption OPTION_EXPORT_MODEL
            = new ConfigurationOption.BooleanOption("export.model",
                    "Export final model to model.xml", Boolean.FALSE, true);

    protected static final ConfigurationOption.BooleanOption OPTION_EXPORT_EXPLICIT_ASSIGNMENTS
    = new ConfigurationOption.BooleanOption("export.explicitassignments",
            "Include all the assignments in the exported model", Boolean.FALSE, true);

    protected static final ConfigurationOption.BooleanOption OPTION_USE_SUFFIXOPT
            = new ConfigurationOption.BooleanOption("use.suffixopt",
                    "Do only use fresh values for non-free suffix values", Boolean.FALSE, true);

    protected static final ConfigurationOption.BooleanOption OPTION_OPTIMIZE_REGCLOSED
            = new ConfigurationOption.BooleanOption("suffixopt.reg.closed",
            		"Use improved optimizations for register closedness (" + LEARNER_SLLAMBDAEQ + " only)", Boolean.FALSE, true);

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

    protected static final ConfigurationOption.BooleanOption OPTION_RWALK_RESET
            = new ConfigurationOption.BooleanOption("rwalk.reset.count",
                    "Reset limit counters after each counterexample", null, false);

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

    protected Random random = null;

    protected boolean useCeOptimizers;

    protected boolean findCounterexamples;

    protected boolean useSuffixOpt;

    protected int maxRounds = -1;

    protected long timeoutMillis = -1L;

    protected boolean exportModel = false;

	protected boolean exportExplicitAssignments = false;

    protected boolean useFresh = false;

    protected final Map<String, TypedTheory> teacherClasses = new HashMap<>();

    protected ConstraintSolver solver;

    protected String learnerName = LEARNER_SLSTAR;

    protected String equivName = EQUIVALENCE_NONE;

    private static final Random RANDOM = new Random();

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

        this.useCeOptimizers = OPTION_USE_CEOPT.parse(config);
        this.maxRounds = OPTION_MAX_ROUNDS.parse(config);
        this.useSuffixOpt = OPTION_USE_SUFFIXOPT.parse(config);
        this.timeoutMillis = OPTION_TIMEOUT.parse(config);
        this.exportModel = OPTION_EXPORT_MODEL.parse(config);
        this.exportExplicitAssignments = OPTION_EXPORT_EXPLICIT_ASSIGNMENTS.parse(config);
        this.useFresh = OPTION_USE_FRESH_VALUES.parse(config);

        this.learnerName = OPTION_LEARNER.parse(config);
        this.equivName = OPTION_EQUIVALENCE.parse(config);

        this.findCounterexamples = !equivName.equals(EQUIVALENCE_NONE);

        String[] parsed = OPTION_TEACHERS.parse(config).split("\\+", -1);
        for (String s : parsed) {
            Pair<String, TypedTheory> pair = parseTeacherConfig(s);
            teacherClasses.put(pair.getFirst(), pair.getSecond());
        }

        this.solver = new ConstraintSolver();
    }

    private Pair<String, TypedTheory> parseTeacherConfig(String config)
            throws ConfigurationException {
        try {
            String[] parts = config.trim().split(":", -1);
            Class<?> cl = Class.forName(parts[1].trim());

            TypedTheory th = (TypedTheory) cl.getDeclaredConstructor().newInstance();
            String t = parts[0].trim();
            // Do this later !!!
            // th.setType(t);
            th.setUseSuffixOpt(this.useSuffixOpt);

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
}
