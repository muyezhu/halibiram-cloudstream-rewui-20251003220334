import React from 'react';

function Usage() {
  return (
    <section id="usage">
      <h2>How to Use CloudStream</h2>
      <ol>
        <li>Install the CloudStream base app. You can find the latest version on the <a href="https://github.com/recloudstream/cloudstream/releases/latest" target="_blank" rel="noopener noreferrer">GitHub releases page</a>.</li>
        <li>Install repositories. You can find a list of repositories in the <a href="https://recloudstream.github.io/csdocs/repositories/" target="_blank" rel="noopener noreferrer">official documentation</a>.</li>
        <li>Go to CloudStream → Settings → Extensions → Your installed Repository, and install your desired extensions.</li>
        <li>Go back to Home and click the "None" button at the bottom right. Then select the category of the extension you have installed and select the extension.</li>
      </ol>
    </section>
  );
}

export default Usage;
