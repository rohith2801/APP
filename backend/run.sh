#!/usr/bin/env zsh
set -euo pipefail

# Helper script to setup and run the FastAPI backend (macOS zsh)
# Usage: ./run.sh [--no-seed] [--port <port>]

ROOT_DIR=$(cd "$(dirname "$0")" && pwd)
cd "$ROOT_DIR"

PORT=8000
SEED=true

# Parse args
while [[ $# -gt 0 ]]; do
  case "$1" in
    --no-seed)
      SEED=false
      shift
      ;;
    --port)
      PORT="$2"
      shift 2
      ;;
    *)
      echo "Unknown argument: $1"
      exit 1
      ;;
  esac
done

# Create virtualenv if missing
if [[ ! -d ".venv" ]]; then
  echo "Creating virtualenv..."
  python3 -m venv .venv
fi

# Activate
source .venv/bin/activate

echo "Upgrading pip..."
python -m pip install --upgrade pip setuptools wheel --quiet

echo "Installing dependencies from requirements.txt..."
pip install -r requirements.txt

if [ $? -ne 0 ]; then
  echo "❌ Installation failed. Check errors above."
  exit 1
fi

echo "✅ Dependencies installed successfully."

# Create .env if missing
if [[ ! -f ".env" ]]; then
  echo "Creating .env with default local values (edit .env for production)..."
  cat > .env <<EOF
# Database Configuration
# Choose database type: "mongo" or "mysql"
DB_TYPE=mysql

# ============ MongoDB Configuration ============
# Only required if DB_TYPE=mongo
MONGO_URL=mongodb://localhost:27017
DB_NAME=attendance_db

# ============ MySQL Configuration ============
# Only required if DB_TYPE=mysql
MYSQL_HOST=localhost
MYSQL_PORT=3306
MYSQL_USER=root
MYSQL_PASSWORD=root
MYSQL_DB=attendance_db

# ============ Security ============
SECRET_KEY=cb854dd486b2c25584a2f118d67f12fb

# ============ CORS ============
CORS_ORIGINS=*
EOF
  echo "Created .env"
fi

# Optional: seed database
if [[ "$SEED" == "true" ]]; then
  echo "Seeding database (will clear existing demo collections)..."
  python3 seed_database.py
fi

# Run server
echo "Starting uvicorn on port $PORT..."
exec uvicorn server:app --host 0.0.0.0 --port $PORT --reload
