import SQLite from 'react-native-sqlite-storage';

SQLite.enablePromise(true);

let db = null;

/**
 * Initializes the SQLite local database.
 * Executes ALTER TABLE schema checks to ensure compatibility with future updates without crashing.
 *
 * @returns {Promise<SQLite.SQLiteDatabase>}
 */
export const initDatabase = async () => {
  try {
    db = await SQLite.openDatabase({
      name: 'MataCare.db',
      location: 'default',
    });

    // Create the cycle logs table
    await db.executeSql(`
      CREATE TABLE IF NOT EXISTS cycle_logs (
        id TEXT PRIMARY KEY,
        start_date TEXT,
        end_date TEXT,
        cycle_length INTEGER,
        period_length INTEGER,
        symptoms TEXT,
        updated_at INTEGER
      );
    `);

    // Create the user metadata / local settings table
    await db.executeSql(`
      CREATE TABLE IF NOT EXISTS user_meta (
        key TEXT PRIMARY KEY,
        value TEXT
      );
    `);

    // Strict ALTER TABLE schema migration checks to prevent crashes when schema columns update
    const [results] = await db.executeSql("PRAGMA table_info(cycle_logs);");
    const existingColumns = [];
    for (let i = 0; i < results.rows.length; i++) {
      existingColumns.push(results.rows.item(i).name);
    }

    if (!existingColumns.includes('symptoms')) {
      await db.executeSql("ALTER TABLE cycle_logs ADD COLUMN symptoms TEXT;");
    }
    if (!existingColumns.includes('updated_at')) {
      await db.executeSql("ALTER TABLE cycle_logs ADD COLUMN updated_at INTEGER;");
    }

    return db;
  } catch (error) {
    console.error("Database initialization failed with exception:", error);
    throw error;
  }
};

/**
 * Retrieves the active database instance.
 * Throws a clean error if called before database initialization completes.
 *
 * @returns {SQLite.SQLiteDatabase}
 */
export const getDatabase = () => {
  if (!db) {
    throw new Error("Database not initialized. Ensure initDatabase() is resolved first.");
  }
  return db;
};
